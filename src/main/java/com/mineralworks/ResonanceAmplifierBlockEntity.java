package com.mineralworks;

import java.util.ArrayList;
import java.util.List;

import com.simibubi.create.content.kinetics.KineticNetwork;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.item.ItemHelper;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.wrapper.CombinedInvWrapper;

/**
 * Resonance Amplifier (endgame): connect it to a kinetic network with a shaft below it and, while it is supplied, it
 * multiplies the stress capacity the network's real sources already provide (x1 to x2, set by the Amplifier Coils
 * around it). It makes no power of its own: with no source on the network, or with a source that is stopped, the
 * bonus is zero.
 *
 * <p>How it works with Create: the capacity of a network is the sum of its sources. This block is not a source. It is
 * an ordinary network member whose stress is <em>negative</em>: base cost minus the bonus. Create adds up the stress of
 * all members, so a negative member lowers the total exactly like extra capacity would. The bonus is recalculated
 * every tick from the capacities that Create reports for the network's sources, so it follows the sources up and
 * down, and disappears the moment the real power stops or the upkeep runs out.
 *
 * <p>Only one amplifier per network works at a time (the one with the lowest position); extra ones idle and use
 * no upkeep.
 *
 * <p>Upkeep while amplifying: one Resonance Crystal per {@link #CRYSTAL_TICKS}, one Mineral Flux per
 * {@link #FLUX_TICKS} and {@link #LAVA_PER_SECOND} mB lava per second. The counters only run down while it is
 * actually amplifying something.
 */
public class ResonanceAmplifierBlockEntity extends KineticBlockEntity implements AnimatedMachine {

	/** Stress the block itself costs, per RPM (256 at 64 RPM = 16384 SU). */
	public static final float BASE_IMPACT = 256f;
	public static final float MAX_FACTOR = 2f;
	public static final int MAX_COILS = 8;

	public static final int CRYSTAL_TICKS = 24000; // 20 minutes
	public static final int FLUX_TICKS = 2400; // 2 minutes
	public static final int LAVA_PER_SECOND = 20;
	/** Every full 100,000 SU of bonus adds one more "unit" of upkeep speed. */
	public static final float RATE_STEP_SU = 100000f;
	public static final int LAVA_CAPACITY = 16000;

	/** Slot 0: Resonance Crystal. Slot 1: Mineral Flux. */
	public final ItemStackHandler fuelInv = new ItemStackHandler(2);
	public final ItemStackHandler bucketInv = new ItemStackHandler(1);
	public final IItemHandler capability = new AmplifierInventory();

	public final FluidTank tank = new FluidTank(LAVA_CAPACITY, fluid -> fluid.getFluid().isSame(Fluids.LAVA)) {
		@Override
		protected void onContentsChanged() {
			if (level != null && !level.isClientSide) {
				setChanged();
				sendData();
			}
		}
	};

	private int crystalTicks;
	private int fluxTicks;
	private int lavaTicks;
	private int coils;
	/** Upkeep speed multiplier (1 = base), synced for the goggles. */
	private int upkeepRate = 1;
	/** True while it is supplied and actually amplifying (synced for the animation and goggles). */
	private boolean running;
	/** Stress per RPM that is taken OFF the network (>= 0). */
	private float bonusPerRpm;
	/** Total bonus in SU at the current speed, for the goggle display. */
	private float bonusTotal;

	public ResonanceAmplifierBlockEntity(BlockPos pos, BlockState state) {
		super(MineralWorksMod.RESONANCE_AMPLIFIER_BE.get(), pos, state);
	}

	// ------------------------------------------------------------------ Create hooks

	/**
	 * The stress this member contributes per RPM. The persisted value ({@code lastStressApplied}) is always the plain
	 * positive base cost: Create uses it when reloading a world and clamps its running totals at zero, so a negative
	 * saved value could leave a permanent error in the network after a reload.
	 */
	@Override
	public float calculateStressApplied() {
		lastStressApplied = BASE_IMPACT;
		return BASE_IMPACT - bonusPerRpm;
	}

	public float coilFactor() {
		return 1f + (MAX_FACTOR - 1f) * Math.min(coils, MAX_COILS) / MAX_COILS;
	}

	private int countCoils() {
		int count = 0;
		for (int dx = -1; dx <= 1; dx++)
			for (int dy = -1; dy <= 1; dy++)
				for (int dz = -1; dz <= 1; dz++) {
					if (dx == 0 && dy == 0 && dz == 0)
						continue;
					if (level.getBlockState(worldPosition.offset(dx, dy, dz)).is(MineralWorksMod.AMPLIFIER_COIL.get()))
						count++;
				}
		return count;
	}

	/** Sum of the capacity (SU) that the real sources of this network provide right now. */
	private float sourceCapacity(KineticNetwork network) {
		float sum = 0;
		for (KineticBlockEntity source : new ArrayList<>(network.sources.keySet())) {
			if (source == this || source.getLevel() == null
				|| source.getLevel().getBlockEntity(source.getBlockPos()) != source)
				continue;
			sum += network.getActualCapacityOf(source);
		}
		return sum;
	}

	/** Another amplifier of the same network that is running and has priority (lower position). */
	private boolean outranked(KineticNetwork network) {
		for (KineticBlockEntity member : new ArrayList<>(network.members.keySet()))
			if (member != this && member instanceof ResonanceAmplifierBlockEntity other && other.running
				&& other.getBlockPos().asLong() < worldPosition.asLong())
				return true;
		return false;
	}

	private boolean refill(int slot, Item item) {
		ItemStack stack = fuelInv.getStackInSlot(slot);
		if (!stack.is(item))
			return false;
		stack.shrink(1);
		return true;
	}

	// ------------------------------------------------------------------ ticking

	@Override
	public void tick() {
		super.tick();

		if (level.isClientSide) {
			if (running) {
				MachineSounds.working(level, worldPosition, SoundEvents.BEACON_AMBIENT, 128, 80, 0.3f);
				if (level.random.nextInt(3) == 0)
					level.addParticle(ParticleTypes.ELECTRIC_SPARK, worldPosition.getX() + level.random.nextDouble(),
						worldPosition.getY() + 0.6 + level.random.nextDouble() * 0.4,
						worldPosition.getZ() + level.random.nextDouble(), 0, 0.02, 0);
			}
			return;
		}

		// empty a lava bucket into the tank
		ItemStack bucket = bucketInv.getStackInSlot(0);
		if (bucket.is(Items.LAVA_BUCKET)
			&& tank.fill(new FluidStack(Fluids.LAVA, 1000), IFluidHandler.FluidAction.SIMULATE) == 1000) {
			tank.fill(new FluidStack(Fluids.LAVA, 1000), IFluidHandler.FluidAction.EXECUTE);
			bucketInv.setStackInSlot(0, new ItemStack(Items.BUCKET));
			setChanged();
			sendData();
		}

		if (level.getGameTime() % 20 == 0)
			coils = countCoils();

		// what could be amplified right now?
		float speed = Math.abs(getTheoreticalSpeed());
		float capacity = 0;
		boolean wanted = false;
		int newRate = 1;
		if (hasNetwork() && speed > 0 && MachineHeadBlock.present(level, worldPosition, "resonance_amplifier")) {
			KineticNetwork network = getOrCreateNetwork();
			capacity = sourceCapacity(network);
			wanted = capacity > 0 && !outranked(network);
			// the bigger the bonus, the faster the upkeep burns: +1 per 100,000 SU of bonus
			newRate = 1 + (int) ((coilFactor() - 1f) * capacity / RATE_STEP_SU);
		}

		// upkeep is only used while there is something to amplify
		boolean supplied = false;
		if (wanted) {
			if (crystalTicks <= 0 && refill(0, MineralWorksMod.RESONANCE_CRYSTAL.get()))
				crystalTicks += CRYSTAL_TICKS;
			if (fluxTicks <= 0 && refill(1, MineralWorksMod.MINERAL_FLUX.get()))
				fluxTicks += FLUX_TICKS;
			if (lavaTicks <= 0 && tank.getFluidAmount() >= LAVA_PER_SECOND * newRate) {
				tank.drain(LAVA_PER_SECOND * newRate, IFluidHandler.FluidAction.EXECUTE);
				lavaTicks = 20;
			}
			supplied = crystalTicks > 0 && fluxTicks > 0 && lavaTicks > 0;
			if (supplied) {
				crystalTicks -= newRate;
				fluxTicks -= newRate;
				lavaTicks--;
			}
		}

		float newBonusPerRpm = supplied ? (coilFactor() - 1f) * capacity / speed : 0;
		float newBonusTotal = newBonusPerRpm * speed;

		boolean toggled = supplied != running;
		boolean changed = Math.abs(newBonusPerRpm - bonusPerRpm) > Math.max(0.5f, bonusPerRpm * 0.005f);
		running = supplied;
		bonusTotal = newBonusTotal;
		upkeepRate = newRate;

		if (toggled || changed) {
			bonusPerRpm = newBonusPerRpm;
			if (hasNetwork())
				getOrCreateNetwork().updateStressFor(this, calculateStressApplied());
			setChanged();
			sendData();
		}
	}

	// ------------------------------------------------------------------ goggles / animation

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		tooltip.add(Component.literal("    ").append(Component.translatable(running
			? "tooltip.mineralworks.amplifier.running" : "tooltip.mineralworks.amplifier.idle")
			.withStyle(running ? ChatFormatting.GREEN : ChatFormatting.RED)));
		tooltip.add(Component.literal("    ").append(Component.translatable("tooltip.mineralworks.amplifier.bonus",
			Math.round(bonusTotal)).withStyle(ChatFormatting.AQUA)));
		tooltip.add(Component.literal("    ").append(Component.translatable("tooltip.mineralworks.amplifier.coils",
			Math.min(coils, MAX_COILS), MAX_COILS, Math.round(coilFactor() * 100)).withStyle(ChatFormatting.GRAY)));
		int rate = Math.max(1, upkeepRate);
		int crystalMinutes = Math.max(0, crystalTicks + fuelInv.getStackInSlot(0).getCount() * CRYSTAL_TICKS) / (1200 * rate);
		int fluxMinutes = Math.max(0, fluxTicks + fuelInv.getStackInSlot(1).getCount() * FLUX_TICKS) / (1200 * rate);
		tooltip.add(Component.literal("    ").append(Component.translatable("tooltip.mineralworks.amplifier.upkeep",
			crystalMinutes, fluxMinutes).withStyle(ChatFormatting.GRAY)));
		tooltip.add(Component.literal("    ").append(Component.translatable("tooltip.mineralworks.amplifier.rate",
			upkeepRate, LAVA_PER_SECOND * upkeepRate).withStyle(ChatFormatting.GRAY)));
		containedFluidTooltip(tooltip, isPlayerSneaking, tank);
		return true;
	}

	@Override
	public ItemStack displayItem() {
		return ItemStack.EMPTY;
	}

	@Override
	public float lavaFraction() {
		return tank.getFluidAmount() / (float) LAVA_CAPACITY;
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
		ItemHelper.dropContents(level, worldPosition, fuelInv);
		ItemHelper.dropContents(level, worldPosition, bucketInv);
	}

	@Override
	public void write(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
		compound.putInt("CrystalTicks", crystalTicks);
		compound.putInt("FluxTicks", fluxTicks);
		compound.putInt("LavaTicks", lavaTicks);
		compound.putBoolean("Running", running);
		compound.putInt("Coils", coils);
		compound.putInt("UpkeepRate", upkeepRate);
		compound.putFloat("BonusPerRpm", bonusPerRpm);
		compound.putFloat("BonusTotal", bonusTotal);
		compound.putInt("Lava", tank.getFluidAmount());
		compound.put("FuelInventory", fuelInv.serializeNBT(registries));
		compound.put("BucketInventory", bucketInv.serializeNBT(registries));
		super.write(compound, registries, clientPacket);
	}

	@Override
	protected void read(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
		upkeepRate = Math.max(1, compound.getInt("UpkeepRate"));
		crystalTicks = compound.getInt("CrystalTicks");
		fluxTicks = compound.getInt("FluxTicks");
		lavaTicks = compound.getInt("LavaTicks");
		running = compound.getBoolean("Running");
		coils = compound.getInt("Coils");
		bonusPerRpm = compound.getFloat("BonusPerRpm");
		bonusTotal = compound.getFloat("BonusTotal");
		int lava = compound.getInt("Lava");
		tank.setFluid(lava > 0 ? new FluidStack(Fluids.LAVA, lava) : FluidStack.EMPTY);
		fuelInv.deserializeNBT(registries, compound.getCompound("FuelInventory"));
		bucketInv.deserializeNBT(registries, compound.getCompound("BucketInventory"));
		super.read(compound, registries, clientPacket);
	}

	public boolean isAccepted(ItemStack stack) {
		return stack.is(Items.LAVA_BUCKET) || stack.is(MineralWorksMod.RESONANCE_CRYSTAL.get())
			|| stack.is(MineralWorksMod.MINERAL_FLUX.get());
	}

	/** Crystal and flux go into their own slots, a lava bucket into the bucket slot; only the empty bucket comes out. */
	private class AmplifierInventory extends CombinedInvWrapper {

		AmplifierInventory() {
			super(fuelInv, bucketInv);
		}

		@Override
		public boolean isItemValid(int slot, ItemStack stack) {
			if (slot == 0)
				return stack.is(MineralWorksMod.RESONANCE_CRYSTAL.get());
			if (slot == 1)
				return stack.is(MineralWorksMod.MINERAL_FLUX.get());
			return stack.is(Items.LAVA_BUCKET) && bucketInv.getStackInSlot(0).isEmpty()
				&& tank.getFluidAmount() + 1000 <= LAVA_CAPACITY;
		}

		@Override
		public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
			if (!isItemValid(slot, stack))
				return stack;
			return super.insertItem(slot, stack, simulate);
		}

		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate) {
			if (slot == 2 && bucketInv.getStackInSlot(0).is(Items.BUCKET))
				return super.extractItem(slot, amount, simulate);
			return ItemStack.EMPTY;
		}
	}
}
