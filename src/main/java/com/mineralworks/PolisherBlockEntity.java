package com.mineralworks;

import java.util.List;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.item.ItemHelper;

import net.createmod.catnip.math.VecHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.wrapper.CombinedInvWrapper;

/**
 * Two "recipes", both ending in Create's polished rose quartz:
 * <ul>
 * <li>Rose quartz -> polished rose quartz</li>
 * <li>Nether quartz + redstone dust -> (rose quartz) -> polished rose quartz, in one go</li>
 * </ul>
 * Work speed scales with the rotation speed of the machine.
 */
public class PolisherBlockEntity extends KineticBlockEntity implements AnimatedMachine {

	/** Work units needed for rose quartz -> polished. At 64 RPM the machine does 4 units per tick. */
	public static final int POLISH_WORK = 200;
	/** Work units needed for nether quartz + redstone -> polished. */
	public static final int FULL_WORK = 400;

	public final ItemStackHandler quartzInv = new ItemStackHandler(1);
	public final ItemStackHandler redstoneInv = new ItemStackHandler(1);
	public final ItemStackHandler outputInv = new ItemStackHandler(1);
	public final IItemHandler capability = new PolisherInventory();

	/** Remaining work units, or -1 when idle. */
	public int timer = -1;

	private static Item roseQuartz;
	private static Item polishedRoseQuartz;

	public PolisherBlockEntity(BlockPos pos, BlockState state) {
		super(MineralWorksMod.POLISHER_BE.get(), pos, state);
	}

	// ------------------------------------------------------------------ animation

	@Override
	public ItemStack displayItem() {
		ItemStack in = quartzInv.getStackInSlot(0);
		return in.isEmpty() ? outputInv.getStackInSlot(0) : in;
	}

	@Override
	public float lavaFraction() {
		return -1;
	}

	// ------------------------------------------------------------------ items

	public static Item roseQuartz() {
		if (roseQuartz == null)
			roseQuartz = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("create", "rose_quartz"));
		return roseQuartz;
	}

	public static Item polishedRoseQuartz() {
		if (polishedRoseQuartz == null)
			polishedRoseQuartz =
				BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("create", "polished_rose_quartz"));
		return polishedRoseQuartz;
	}

	private static boolean isQuartzInput(ItemStack stack) {
		return stack.is(Items.QUARTZ) || stack.is(roseQuartz());
	}

	private static boolean isRedstoneInput(ItemStack stack) {
		return stack.is(Items.REDSTONE);
	}

	public static boolean isAcceptedInput(ItemStack stack) {
		return isQuartzInput(stack) || isRedstoneInput(stack);
	}

	private enum Job {
		POLISH_ONLY(POLISH_WORK), FULL(FULL_WORK);

		final int work;

		Job(int work) {
			this.work = work;
		}
	}

	private Job currentJob() {
		ItemStack quartz = quartzInv.getStackInSlot(0);
		if (quartz.isEmpty())
			return null;
		if (quartz.is(roseQuartz()))
			return Job.POLISH_ONLY;
		if (quartz.is(Items.QUARTZ) && !redstoneInv.getStackInSlot(0).isEmpty())
			return Job.FULL;
		return null;
	}

	private boolean outputHasRoom() {
		ItemStack out = outputInv.getStackInSlot(0);
		return out.isEmpty() || (out.is(polishedRoseQuartz()) && out.getCount() < out.getMaxStackSize());
	}

	// ------------------------------------------------------------------ ticking

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		behaviours.add(new DirectBeltInputBehaviour(this));
		super.addBehaviours(behaviours);
	}

	public int getProcessingSpeed() {
		return Mth.clamp((int) Math.abs(getSpeed() / 16f), 1, 512);
	}

	@Override
	public void tick() {
		super.tick();

		if (getSpeed() == 0 || !MachineHeadBlock.present(level, worldPosition, "rose_quartz_polisher"))
			return;

		if (timer < 0) {
			if (level.isClientSide)
				return;
			Job job = currentJob();
			if (job == null || !outputHasRoom())
				return;
			timer = job.work;
			sendData();
			return;
		}

		timer -= getProcessingSpeed();

		if (level.isClientSide) {
			spawnParticles();
			MachineSounds.working(level, worldPosition, SoundEvents.GRINDSTONE_USE, getSpeed(), 20, 0.15f);
			return;
		}

		if (timer <= 0)
			finishJob();
	}

	private void finishJob() {
		Job job = currentJob();
		timer = -1;
		if (job == null || !outputHasRoom()) {
			sendData();
			return;
		}

		quartzInv.getStackInSlot(0).shrink(1);
		if (job == Job.FULL)
			redstoneInv.getStackInSlot(0).shrink(1);

		ItemStack out = outputInv.getStackInSlot(0);
		if (out.isEmpty())
			outputInv.setStackInSlot(0, new ItemStack(polishedRoseQuartz()));
		else
			out.grow(1);

		setChanged();
		sendData();
	}

	private void spawnParticles() {
		ItemStack quartz = quartzInv.getStackInSlot(0);
		if (quartz.isEmpty() || level.random.nextInt(2) != 0)
			return;

		float angle = level.random.nextFloat() * 360;
		Vec3 offset = VecHelper.rotate(new Vec3(0, 0, 0.35f), angle, Axis.Y);
		Vec3 center = VecHelper.getCenterOf(worldPosition)
			.add(offset)
			.add(0, 0.05, 0);
		Vec3 motion = VecHelper.rotate(offset, getSpeed() > 0 ? 25 : -25, Axis.Y)
			.subtract(offset)
			.scale(0.5);

		level.addParticle(new ItemParticleOption(ParticleTypes.ITEM, quartz), center.x, center.y, center.z, motion.x,
			motion.y + 0.05, motion.z);
		if (level.random.nextInt(4) == 0)
			level.addParticle(ParticleTypes.END_ROD, center.x, center.y + 0.1, center.z, 0, 0.03, 0);
		if (quartz.is(Items.QUARTZ) && level.random.nextInt(3) == 0)
			level.addParticle(DustParticleOptions.REDSTONE, center.x, center.y, center.z, 0, 0.02, 0);
	}

	// ------------------------------------------------------------------ lifecycle / saving

	@Override
	public void invalidate() {
		super.invalidate();
		invalidateCapabilities();
	}

	@Override
	public void destroy() {
		super.destroy();
		ItemHelper.dropContents(level, worldPosition, quartzInv);
		ItemHelper.dropContents(level, worldPosition, redstoneInv);
		ItemHelper.dropContents(level, worldPosition, outputInv);
	}

	@Override
	public void write(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
		compound.putInt("Timer", timer);
		compound.put("QuartzInventory", quartzInv.serializeNBT(registries));
		compound.put("RedstoneInventory", redstoneInv.serializeNBT(registries));
		compound.put("OutputInventory", outputInv.serializeNBT(registries));
		super.write(compound, registries, clientPacket);
	}

	@Override
	protected void read(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
		timer = compound.contains("Timer") ? compound.getInt("Timer") : -1;
		quartzInv.deserializeNBT(registries, compound.getCompound("QuartzInventory"));
		redstoneInv.deserializeNBT(registries, compound.getCompound("RedstoneInventory"));
		outputInv.deserializeNBT(registries, compound.getCompound("OutputInventory"));
		super.read(compound, registries, clientPacket);
	}

	// ------------------------------------------------------------------ automation (belts, funnels, hoppers...)

	/**
	 * Slot 0: quartz / rose quartz in, slot 1: redstone in, slot 2: polished rose quartz out. Inputs can only be
	 * inserted, the output can only be extracted.
	 */
	private class PolisherInventory extends CombinedInvWrapper {

		PolisherInventory() {
			super(quartzInv, redstoneInv, outputInv);
		}

		private boolean isOutput(int slot) {
			return getHandlerFromIndex(getIndexForSlot(slot)) == outputInv;
		}

		@Override
		public boolean isItemValid(int slot, ItemStack stack) {
			if (isOutput(slot))
				return false;
			IItemHandler handler = getHandlerFromIndex(getIndexForSlot(slot));
			if (handler == quartzInv)
				return isQuartzInput(stack);
			return isRedstoneInput(stack);
		}

		@Override
		public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
			if (!isItemValid(slot, stack))
				return stack;
			return super.insertItem(slot, stack, simulate);
		}

		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate) {
			if (!isOutput(slot))
				return ItemStack.EMPTY;
			return super.extractItem(slot, amount, simulate);
		}
	}
}
