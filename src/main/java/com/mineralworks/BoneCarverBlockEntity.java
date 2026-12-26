package com.mineralworks;

import static com.mineralworks.OreRecipe.in;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Bone Carver (64 RPM minimum, no lava): carves a bone block into two synthetic bones. Synthetic bone is worth less
 * than real bone: 1 bone meal (instead of 3) and 1 bone char (instead of 2).
 */
public class BoneCarverBlockEntity extends OreMachineBlockEntity {

	public static final int MIN_SPEED = 64;

	public BoneCarverBlockEntity(BlockPos pos, BlockState state) {
		super(MineralWorksMod.BONE_CARVER_BE.get(), pos, state);
	}

	@Override
	public int minSpeed() {
		return MIN_SPEED;
	}

	@Override
	public String machineId() {
		return "bone_carver";
	}

	@Override
	public float lavaFraction() {
		return -1;
	}

	@Override
	protected SoundEvent workSound() {
		return SoundEvents.GRINDSTONE_USE;
	}

	@Override
	public void tick() {
		super.tick();
		if (!level.isClientSide || progress(0) < 0 || level.random.nextInt(2) != 0)
			return;
		// bone chips fly off the block
		level.addParticle(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.BONE_MEAL)),
			worldPosition.getX() + 0.5, worldPosition.getY() + 0.7, worldPosition.getZ() + 0.5,
			(level.random.nextDouble() - 0.5) * 0.15, 0.08, (level.random.nextDouble() - 0.5) * 0.15);
	}
}
