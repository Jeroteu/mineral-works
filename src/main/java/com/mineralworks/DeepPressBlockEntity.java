package com.mineralworks;

import static com.mineralworks.OreRecipe.in;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Deep Press (late game, 256 RPM minimum): extreme heat and pressure. Makes diamond scrap from bone char, and very
 * rarely (5%) a netherite scrap nugget.
 */
public class DeepPressBlockEntity extends OreMachineBlockEntity {

	public static final int MIN_SPEED = 256;

	public DeepPressBlockEntity(BlockPos pos, BlockState state) {
		super(MineralWorksMod.DEEP_PRESS_BE.get(), pos, state);
	}

	private float lastPhase;

	/** Position in the slam cycle, 0 to 1. One cycle takes 2 seconds at 256 RPM. */
	public float slamPhase(float partialTicks) {
		float cycles = (level.getGameTime() + partialTicks) * Math.abs(getSpeed()) / 256f / 40f;
		return cycles - (float) Math.floor(cycles);
	}

	/** How far the piston head is pushed down, 0 (raised) to 1 (slammed), or 0 when not working. */
	public float slamDepth(float partialTicks) {
		if (progress(partialTicks) < 0)
			return 0;
		float phase = slamPhase(partialTicks);
		if (phase < 0.60f)
			return 0;
		if (phase < 0.72f)
			return (phase - 0.60f) / 0.12f;
		if (phase < 0.80f)
			return 1;
		return 1 - (phase - 0.80f) / 0.20f;
	}

	@Override
	public void tick() {
		super.tick();
		if (!level.isClientSide)
			return;
		if (progress(0) < 0) {
			lastPhase = 0;
			return;
		}
		float phase = slamPhase(0);
		if (lastPhase < 0.72f && phase >= 0.72f) {
			// the head hits the workpiece
			for (int i = 0; i < 6; i++)
				level.addParticle(ParticleTypes.LARGE_SMOKE, worldPosition.getX() + 0.2 + level.random.nextDouble() * 0.6,
					worldPosition.getY() + 0.65, worldPosition.getZ() + 0.2 + level.random.nextDouble() * 0.6, 0, 0.03, 0);
			level.addParticle(ParticleTypes.FLAME, worldPosition.getX() + 0.5, worldPosition.getY() + 0.7,
				worldPosition.getZ() + 0.5, 0, 0.05, 0);
			level.playLocalSound(worldPosition, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.25f, 0.6f, false);
		}
		lastPhase = phase;
	}

	@Override
	protected net.minecraft.sounds.SoundEvent finishSound() {
		return SoundEvents.ANVIL_USE;
	}

	@Override
	public int minSpeed() {
		return MIN_SPEED;
	}

	@Override
	public String machineId() {
		return "deep_press";
	}
}
