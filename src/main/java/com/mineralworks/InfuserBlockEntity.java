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
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.wrapper.CombinedInvWrapper;

/**
 * Glowstone Infuser: redstone "charged" with gold and lava becomes glowstone dust.
 * <pre>1 redstone dust + 1 gold nugget + 125 mB lava  ->  2 glowstone dust</pre>
 * Lava can be piped in or fed as buckets, exactly like the Redstone Synthesizer. The glowstone dust is the booster
 * for the Synthesizer, which closes the loop: no crops anywhere.
 */
public class InfuserBlockEntity extends KineticBlockEntity implements AnimatedMachine {

	/** Work units per cycle. At 64 RPM the machine does 4 units per tick (~4 seconds). */
	public static final int WORK = 300;
	public static final int YIELD = 2;
	public static final int LAVA_PER_CYCLE = 125;
	public static final int LAVA_PER_BUCKET = 1000;
	public static final int LAVA_CAPACITY = 4000;

	public final ItemStackHandler redstoneInv = new ItemStackHandler(1);
	public final ItemStackHandler goldInv = new ItemStackHandler(1);
	/** Holds a lava bucket until it is emptied into the tank, then the empty bucket until it is taken out. */
	public final ItemStackHandler bucketInv = new ItemStackHandler(1);
	public final ItemStackHandler outputInv = new ItemStackHandler(1);
	public final IItemHandler capability = new InfuserInventory();

	public final FluidTank tank = new FluidTank(LAVA_CAPACITY, fluid -> fluid.getFluid().isSame(Fluids.LAVA)) {
		@Override
		protected void onContentsChanged() {
			if (level != null && !level.isClientSide) {
				setChanged();
				sendData();
			}
		}
	};

	/** Remaining work units, or -1 when idle. */
	public int timer = -1;

	public InfuserBlockEntity(BlockPos pos, BlockState state) {
		super(MineralWorksMod.INFUSER_BE.get(), pos, state);
	}

	@Override
	public ItemStack displayItem() {
		ItemStack in = redstoneInv.getStackInSlot(0);
		return in.isEmpty() ? outputInv.getStackInSlot(0) : in;
	}

	@Override
	public float lavaFraction() {
		return tank.getFluidAmount() / (float) LAVA_CAPACITY;
	}

	public static boolean isRedstone(ItemStack stack) {
		return stack.is(Items.REDSTONE);
	}

	public static boolean isGold(ItemStack stack) {
		return stack.is(Items.GOLD_NUGGET);
	}

	public static boolean isLavaBucket(ItemStack stack) {
		return stack.is(Items.LAVA_BUCKET);
	}

	public static boolean isAcceptedInput(ItemStack stack) {
		return isRedstone(stack) || isGold(stack) || isLavaBucket(stack);
	}

	private boolean outputHasRoom() {
		ItemStack out = outputInv.getStackInSlot(0);
		return out.isEmpty() || (out.is(Items.GLOWSTONE_DUST) && out.getCount() + YIELD <= out.getMaxStackSize());
	}

	private boolean canWork() {
		return !redstoneInv.getStackInSlot(0).isEmpty() && !goldInv.getStackInSlot(0).isEmpty()
			&& tank.getFluidAmount() >= LAVA_PER_CYCLE && outputHasRoom();
	}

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

		// Empty a lava bucket into the tank (works even when the machine is not spinning)
		if (!level.isClientSide) {
			ItemStack bucket = bucketInv.getStackInSlot(0);
			if (isLavaBucket(bucket) && tank.fill(new FluidStack(Fluids.LAVA, LAVA_PER_BUCKET),
				IFluidHandler.FluidAction.SIMULATE) == LAVA_PER_BUCKET) {
				tank.fill(new FluidStack(Fluids.LAVA, LAVA_PER_BUCKET), IFluidHandler.FluidAction.EXECUTE);
				bucketInv.setStackInSlot(0, new ItemStack(Items.BUCKET));
				setChanged();
				sendData();
			}
		}

		if (getSpeed() == 0 || !MachineHeadBlock.present(level, worldPosition, "glowstone_infuser"))
			return;

		if (timer < 0) {
			if (level.isClientSide || !canWork())
				return;
			timer = WORK;
			sendData();
			return;
		}

		timer -= getProcessingSpeed();

		if (level.isClientSide) {
			spawnParticles();
			if (level.random.nextInt(5) == 0)
				level.addParticle(ParticleTypes.GLOW, worldPosition.getX() + 0.2 + level.random.nextDouble() * 0.6, worldPosition.getY() + 0.8, worldPosition.getZ() + 0.2 + level.random.nextDouble() * 0.6, 0, 0.02, 0);
			MachineSounds.working(level, worldPosition, SoundEvents.BLASTFURNACE_FIRE_CRACKLE, getSpeed(), 15, 0.2f);
			return;
		}

		if (timer <= 0)
			finishJob();
	}

	private void finishJob() {
		timer = -1;
		if (!canWork()) {
			sendData();
			return;
		}

		redstoneInv.getStackInSlot(0).shrink(1);
		goldInv.getStackInSlot(0).shrink(1);
		tank.drain(LAVA_PER_CYCLE, IFluidHandler.FluidAction.EXECUTE);

		ItemStack out = outputInv.getStackInSlot(0);
		if (out.isEmpty())
			outputInv.setStackInSlot(0, new ItemStack(Items.GLOWSTONE_DUST, YIELD));
		else
			out.grow(YIELD);

		setChanged();
		sendData();
	}

	private void spawnParticles() {
		ItemStack input = redstoneInv.getStackInSlot(0);
		if (input.isEmpty() || level.random.nextInt(2) != 0)
			return;

		Vec3 offset = VecHelper.rotate(new Vec3(0, 0, 0.35f), level.random.nextFloat() * 360, Axis.Y);
		Vec3 center = VecHelper.getCenterOf(worldPosition)
			.add(offset)
			.add(0, 0.05, 0);
		Vec3 motion = VecHelper.rotate(offset, getSpeed() > 0 ? 25 : -25, Axis.Y)
			.subtract(offset)
			.scale(0.5);

		level.addParticle(new ItemParticleOption(ParticleTypes.ITEM, input), center.x, center.y, center.z, motion.x,
			motion.y + 0.05, motion.z);
		if (level.random.nextInt(3) == 0)
			level.addParticle(ParticleTypes.FLAME, center.x, center.y + 0.1, center.z, 0, 0.03, 0);
		if (level.random.nextInt(2) == 0)
			level.addParticle(ParticleTypes.END_ROD, center.x, center.y + 0.1, center.z, 0, 0.02, 0);
	}

	@Override
	public void invalidate() {
		super.invalidate();
		invalidateCapabilities();
	}

	@Override
	public void destroy() {
		super.destroy();
		ItemHelper.dropContents(level, worldPosition, redstoneInv);
		ItemHelper.dropContents(level, worldPosition, goldInv);
		ItemHelper.dropContents(level, worldPosition, bucketInv);
		ItemHelper.dropContents(level, worldPosition, outputInv);
	}

	@Override
	public void write(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
		compound.putInt("Timer", timer);
		compound.putInt("Lava", tank.getFluidAmount());
		compound.put("RedstoneInventory", redstoneInv.serializeNBT(registries));
		compound.put("GoldInventory", goldInv.serializeNBT(registries));
		compound.put("BucketInventory", bucketInv.serializeNBT(registries));
		compound.put("OutputInventory", outputInv.serializeNBT(registries));
		super.write(compound, registries, clientPacket);
	}

	@Override
	protected void read(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
		timer = compound.contains("Timer") ? compound.getInt("Timer") : -1;
		int lavaAmount = compound.getInt("Lava");
		tank.setFluid(lavaAmount > 0 ? new FluidStack(Fluids.LAVA, lavaAmount) : FluidStack.EMPTY);
		redstoneInv.deserializeNBT(registries, compound.getCompound("RedstoneInventory"));
		goldInv.deserializeNBT(registries, compound.getCompound("GoldInventory"));
		bucketInv.deserializeNBT(registries, compound.getCompound("BucketInventory"));
		outputInv.deserializeNBT(registries, compound.getCompound("OutputInventory"));
		super.read(compound, registries, clientPacket);
	}

	/**
	 * Slot 0: redstone in, slot 1: gold nuggets in, slot 2: lava bucket in / empty bucket out, slot 3: glowstone dust
	 * out.
	 */
	private class InfuserInventory extends CombinedInvWrapper {

		InfuserInventory() {
			super(redstoneInv, goldInv, bucketInv, outputInv);
		}

		private IItemHandler handlerOf(int slot) {
			return getHandlerFromIndex(getIndexForSlot(slot));
		}

		@Override
		public boolean isItemValid(int slot, ItemStack stack) {
			IItemHandler h = handlerOf(slot);
			if (h == redstoneInv)
				return isRedstone(stack);
			if (h == goldInv)
				return isGold(stack);
			if (h == bucketInv)
				return isLavaBucket(stack) && bucketInv.getStackInSlot(0).isEmpty()
					&& tank.getFluidAmount() + LAVA_PER_BUCKET <= LAVA_CAPACITY;
			return false;
		}

		@Override
		public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
			if (!isItemValid(slot, stack))
				return stack;
			return super.insertItem(slot, stack, simulate);
		}

		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate) {
			IItemHandler h = handlerOf(slot);
			if (h == outputInv)
				return super.extractItem(slot, amount, simulate);
			if (h == bucketInv && bucketInv.getStackInSlot(0).is(Items.BUCKET))
				return super.extractItem(slot, amount, simulate);
			return ItemStack.EMPTY;
		}
	}
}
