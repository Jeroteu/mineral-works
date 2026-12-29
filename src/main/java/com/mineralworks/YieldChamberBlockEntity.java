package com.mineralworks;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.particles.ParticleTypes;

import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Yield Chamber (endgame, 128 RPM minimum, very high stress): put it next to a machine. Whenever that machine finishes
 * a job, the chamber multiplies the output by {@link #MULTIPLIER} and uses up some of its upkeep:
 * a Heat Catalyst (lasts {@link #CATALYST_CHARGES} boosted jobs), Coolant (lasts {@link #COOLANT_CHARGES} boosted jobs)
 * and {@link #LAVA_PER_BOOST} mB lava per boosted job. Recipes marked "boostable": false are never multiplied.
 * It has no recipes of its own, it only uses the shared tank, bucket slot and input slots.
 */
public class YieldChamberBlockEntity extends OreMachineBlockEntity {

	public static final int MIN_SPEED = 128;
	public static final int MULTIPLIER = 2;
	public static final int CATALYST_CHARGES = 24;
	public static final int COOLANT_CHARGES = 12;
	public static final int LAVA_PER_BOOST = 250;

	private int catalystCharges;
	private int coolantCharges;

	public YieldChamberBlockEntity(BlockPos pos, BlockState state) {
		super(MineralWorksMod.YIELD_CHAMBER_BE.get(), pos, state);
	}

	@Override
	public String machineId() {
		return "yield_chamber";
	}

	@Override
	public int minSpeed() {
		return MIN_SPEED;
	}

	@Override
	public boolean isAccepted(ItemStack stack) {
		return stack.is(Items.LAVA_BUCKET) || stack.is(MineralWorksMod.HEAT_CATALYST.get())
			|| stack.is(MineralWorksMod.COOLANT.get());
	}

	private boolean catalystAvailable() {
		return catalystCharges > 0 || countOf(MineralWorksMod.HEAT_CATALYST.get()) > 0;
	}

	private boolean coolantAvailable() {
		return coolantCharges > 0 || countOf(MineralWorksMod.COOLANT.get()) > 0;
	}

	private boolean ready() {
		return Math.abs(getSpeed()) >= MIN_SPEED && catalystAvailable() && coolantAvailable()
			&& tank.getFluidAmount() >= LAVA_PER_BOOST;
	}

	/**
	 * Called (server side) by the machine next to this chamber when it finishes a boostable job. Returns the output
	 * multiplier, using up one charge of each upkeep item and the lava, or 1 when the chamber is not ready (in that
	 * case nothing at all is used up).
	 */
	public int tryBoost() {
		if (level == null || level.isClientSide || !hasHead() || !ready())
			return 1;
		if (catalystCharges <= 0) {
			consume(MineralWorksMod.HEAT_CATALYST.get(), 1);
			catalystCharges = CATALYST_CHARGES;
		}
		if (coolantCharges <= 0) {
			consume(MineralWorksMod.COOLANT.get(), 1);
			coolantCharges = COOLANT_CHARGES;
		}
		catalystCharges--;
		coolantCharges--;
		tank.drain(LAVA_PER_BOOST, IFluidHandler.FluidAction.EXECUTE);
		setChanged();
		sendData();
		return MULTIPLIER;
	}

	@Override
	public Status status() {
		if (!hasHead())
			return Status.NO_HEAD;
		if (Math.abs(getSpeed()) < MIN_SPEED)
			return Status.TOO_SLOW;
		if (tank.getFluidAmount() < LAVA_PER_BOOST)
			return Status.NO_LAVA;
		if (!catalystAvailable() || !coolantAvailable())
			return Status.WAITING;
		return Status.WORKING;
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		super.addToGoggleTooltip(tooltip, isPlayerSneaking);
		tooltip.add(Component.literal("    ").append(Component.translatable("tooltip.mineralworks.charges.catalyst",
			catalystCharges + countOf(MineralWorksMod.HEAT_CATALYST.get()) * CATALYST_CHARGES)
			.withStyle(ChatFormatting.GRAY)));
		tooltip.add(Component.literal("    ").append(Component.translatable("tooltip.mineralworks.charges.coolant",
			coolantCharges + countOf(MineralWorksMod.COOLANT.get()) * COOLANT_CHARGES)
			.withStyle(ChatFormatting.GRAY)));
		return true;
	}

	@Override
	public void tick() {
		super.tick();
		// a faint glow while it is ready to boost its neighbour
		if (level.isClientSide && level.getGameTime() % 8 == 0 && ready())
			level.addParticle(ParticleTypes.ELECTRIC_SPARK, worldPosition.getX() + 0.2 + level.random.nextDouble() * 0.6,
				worldPosition.getY() + 0.7, worldPosition.getZ() + 0.2 + level.random.nextDouble() * 0.6, 0, 0.02, 0);
	}

	@Override
	public void write(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
		compound.putInt("CatalystCharges", catalystCharges);
		compound.putInt("CoolantCharges", coolantCharges);
		super.write(compound, registries, clientPacket);
	}

	@Override
	protected void read(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
		catalystCharges = compound.getInt("CatalystCharges");
		coolantCharges = compound.getInt("CoolantCharges");
		super.read(compound, registries, clientPacket);
	}
}
