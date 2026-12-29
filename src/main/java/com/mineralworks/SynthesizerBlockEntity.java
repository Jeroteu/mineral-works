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
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.wrapper.CombinedInvWrapper;

/**
 * Redstone Synthesizer. Heated, pressurised stone plus a bit of metal becomes redstone:
 * <pre>1 cobblestone + 1 iron nugget (catalyst) + 250 mB lava  ->  4 redstone dust</pre>
 * Optional: 1 glowstone dust per cycle as a booster makes it 6 redstone dust.
 * Lava can be piped in (Create fluid pipes, any fluid handler) or fed as lava buckets (1000 mB each); the tank holds
 * 4000 mB. The emptied bucket can be taken back out.
 * Cobblestone comes from a cobble generator, lava from a lava source, so nothing here is farmed.
 */
public class SynthesizerBlockEntity extends KineticBlockEntity implements AnimatedMachine {

	/** Work units per cycle. At 64 RPM the machine does 4 units per tick (~7.5 seconds). */
	public static final int WORK = 600;
	public static final int YIELD = 4;
	/** Yield of a cycle when a glowstone dust is used as booster. */
	public static final int BOOSTED_YIELD = 6;
	public static final int LAVA_PER_CYCLE = 250;
	public static final int LAVA_PER_BUCKET = 1000;
	public static final int LAVA_CAPACITY = 4000;

	public final ItemStackHandler cobbleInv = new ItemStackHandler(1);
	public final ItemStackHandler nuggetInv = new ItemStackHandler(1);
	/** Holds a lava bucket until it is emptied into the tank, then the empty bucket until it is taken out. */
	public final ItemStackHandler bucketInv = new ItemStackHandler(1);
	/** Optional booster: one glowstone dust per cycle raises the redstone output from 4 to 6. */
	public final ItemStackHandler glowInv = new ItemStackHandler(1);
	public final ItemStackHandler outputInv = new ItemStackHandler(1);
	public final IItemHandler capability = new SynthesizerInventory();

	/** Lava tank. Exposed as a fluid handler, so Create pipes (and buckets, tanks...) can fill it. */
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

	public SynthesizerBlockEntity(BlockPos pos, BlockState state) {
		super(MineralWorksMod.SYNTHESIZER_BE.get(), pos, state);
	}

	@Override
	public ItemStack displayItem() {
		ItemStack in = cobbleInv.getStackInSlot(0);
		return in.isEmpty() ? outputInv.getStackInSlot(0) : in;
	}

	@Override
	public float lavaFraction() {
		return tank.getFluidAmount() / (float) LAVA_CAPACITY;
	}

	public static boolean isCobble(ItemStack stack) {
		return stack.is(Items.COBBLESTONE);
	}

	public static boolean isNugget(ItemStack stack) {
		return stack.is(Items.IRON_NUGGET);
	}

	public static boolean isLavaBucket(ItemStack stack) {
		return stack.is(Items.LAVA_BUCKET);
	}

	public static boolean isGlowstone(ItemStack stack) {
		return stack.is(Items.GLOWSTONE_DUST);
	}

	public static boolean isAcceptedInput(ItemStack stack) {
		return isCobble(stack) || isNugget(stack) || isLavaBucket(stack) || isGlowstone(stack);
	}

	private int currentYield() {
		return glowInv.getStackInSlot(0).isEmpty() ? YIELD : BOOSTED_YIELD;
	}

	private boolean outputHasRoom() {
		ItemStack out = outputInv.getStackInSlot(0);
		return out.isEmpty() || (out.is(Items.REDSTONE) && out.getCount() + currentYield() <= out.getMaxStackSize());
	}

	private boolean canWork() {
		return !cobbleInv.getStackInSlot(0).isEmpty() && !nuggetInv.getStackInSlot(0).isEmpty()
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
			if (isLavaBucket(bucket)
				&& tank.fill(new FluidStack(Fluids.LAVA, LAVA_PER_BUCKET), IFluidHandler.FluidAction.SIMULATE) == LAVA_PER_BUCKET) {
				tank.fill(new FluidStack(Fluids.LAVA, LAVA_PER_BUCKET), IFluidHandler.FluidAction.EXECUTE);
				bucketInv.setStackInSlot(0, new ItemStack(Items.BUCKET));
				setChanged();
				sendData();
			}
		}

		if (getSpeed() == 0 || !MachineHeadBlock.present(level, worldPosition, "redstone_synthesizer"))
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
				level.addParticle(ParticleTypes.ELECTRIC_SPARK, worldPosition.getX() + 0.2 + level.random.nextDouble() * 0.6, worldPosition.getY() + 0.8, worldPosition.getZ() + 0.2 + level.random.nextDouble() * 0.6, 0, 0.02, 0);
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

		int yield = currentYield();
		if (yield == BOOSTED_YIELD)
			glowInv.getStackInSlot(0).shrink(1);
		cobbleInv.getStackInSlot(0).shrink(1);
		nuggetInv.getStackInSlot(0).shrink(1);
		tank.drain(LAVA_PER_CYCLE, IFluidHandler.FluidAction.EXECUTE);

		ItemStack out = outputInv.getStackInSlot(0);
		if (out.isEmpty())
			outputInv.setStackInSlot(0, new ItemStack(Items.REDSTONE, yield));
		else
			out.grow(yield);

		setChanged();
		sendData();
	}

	private void spawnParticles() {
		ItemStack input = cobbleInv.getStackInSlot(0);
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
		if (level.random.nextInt(3) == 0)
			level.addParticle(DustParticleOptions.REDSTONE, center.x, center.y + 0.1, center.z, 0, 0.02, 0);
	}

	@Override
	public void invalidate() {
		super.invalidate();
		invalidateCapabilities();
	}

	@Override
	public void destroy() {
		super.destroy();
		ItemHelper.dropContents(level, worldPosition, cobbleInv);
		ItemHelper.dropContents(level, worldPosition, nuggetInv);
		ItemHelper.dropContents(level, worldPosition, bucketInv);
		ItemHelper.dropContents(level, worldPosition, glowInv);
		ItemHelper.dropContents(level, worldPosition, outputInv);
	}

	@Override
	public void write(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
		compound.putInt("Timer", timer);
		compound.putInt("Lava", tank.getFluidAmount());
		compound.put("CobbleInventory", cobbleInv.serializeNBT(registries));
		compound.put("NuggetInventory", nuggetInv.serializeNBT(registries));
		compound.put("BucketInventory", bucketInv.serializeNBT(registries));
		compound.put("GlowInventory", glowInv.serializeNBT(registries));
		compound.put("OutputInventory", outputInv.serializeNBT(registries));
		super.write(compound, registries, clientPacket);
	}

	@Override
	protected void read(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
		timer = compound.contains("Timer") ? compound.getInt("Timer") : -1;
		int lavaAmount = compound.getInt("Lava");
		tank.setFluid(lavaAmount > 0 ? new FluidStack(Fluids.LAVA, lavaAmount) : FluidStack.EMPTY);
		cobbleInv.deserializeNBT(registries, compound.getCompound("CobbleInventory"));
		nuggetInv.deserializeNBT(registries, compound.getCompound("NuggetInventory"));
		bucketInv.deserializeNBT(registries, compound.getCompound("BucketInventory"));
		glowInv.deserializeNBT(registries, compound.getCompound("GlowInventory"));
		outputInv.deserializeNBT(registries, compound.getCompound("OutputInventory"));
		super.read(compound, registries, clientPacket);
	}

	/**
	 * Slot 0: cobblestone in, slot 1: iron nuggets in, slot 2: lava bucket in / empty bucket out, slot 3:
	 * glowstone dust booster in, slot 4: redstone out.
	 */
	private class SynthesizerInventory extends CombinedInvWrapper {

		SynthesizerInventory() {
			super(cobbleInv, nuggetInv, bucketInv, glowInv, outputInv);
		}

		private IItemHandler handlerOf(int slot) {
			return getHandlerFromIndex(getIndexForSlot(slot));
		}

		@Override
		public boolean isItemValid(int slot, ItemStack stack) {
			IItemHandler h = handlerOf(slot);
			if (h == cobbleInv)
				return isCobble(stack);
			if (h == nuggetInv)
				return isNugget(stack);
			if (h == glowInv)
				return isGlowstone(stack);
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
			// only the emptied bucket may leave
			if (h == bucketInv && bucketInv.getStackInSlot(0).is(Items.BUCKET))
				return super.extractItem(slot, amount, simulate);
			return ItemStack.EMPTY;
		}
	}
}
