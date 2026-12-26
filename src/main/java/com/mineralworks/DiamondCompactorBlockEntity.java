package com.mineralworks;

import static com.mineralworks.OreRecipe.in;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Diamond Compactor (128 RPM minimum): sinters 8 diamond scraps into one diamond. On the client the scraps hover in a
 * ring above the machine, drift together while it works, and a piston presses them into a diamond.
 */
public class DiamondCompactorBlockEntity extends OreMachineBlockEntity {

	public static final int MIN_SPEED = 128;
	public static final int SCRAPS_PER_DIAMOND = 8;
	private float lastProgress = -1;

	public DiamondCompactorBlockEntity(BlockPos pos, BlockState state) {
		super(MineralWorksMod.DIAMOND_COMPACTOR_BE.get(), pos, state);
	}

	@Override
	protected SoundEvent finishSound() {
		return SoundEvents.AMETHYST_BLOCK_CHIME;
	}

	@Override
	public int minSpeed() {
		return MIN_SPEED;
	}

	@Override
	public String machineId() {
		return "diamond_compactor";
	}

	@Override
	protected SoundEvent workSound() {
		return SoundEvents.PISTON_EXTEND;
	}

	/** How far the piston is pressed down, 0 (raised) to 1 (fully pressed). */
	public float pressDepth(float partialTicks) {
		float p = progress(partialTicks);
		if (p < 0.70f)
			return 0;
		if (p < 0.85f)
			return (p - 0.70f) / 0.15f;
		if (p < 0.93f)
			return 1;
		return 1 - (p - 0.93f) / 0.07f;
	}

	@Override
	public void tick() {
		super.tick();
		if (!level.isClientSide)
			return;
		float p = progress(0);
		if (lastProgress >= 0 && lastProgress < 0.85f && p >= 0.85f) {
			// the scraps fuse
			for (int i = 0; i < 12; i++)
				level.addParticle(ParticleTypes.END_ROD, worldPosition.getX() + 0.5, worldPosition.getY() + 0.7,
					worldPosition.getZ() + 0.5, (level.random.nextDouble() - 0.5) * 0.15, level.random.nextDouble() * 0.1,
					(level.random.nextDouble() - 0.5) * 0.15);
			level.addParticle(ParticleTypes.FLASH, worldPosition.getX() + 0.5, worldPosition.getY() + 0.7,
				worldPosition.getZ() + 0.5, 0, 0, 0);
			level.playLocalSound(worldPosition, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.BLOCKS, 0.6f, 1.2f, false);
		}
		lastProgress = p;
	}
}
