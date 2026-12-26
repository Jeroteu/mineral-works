package com.mineralworks;

import net.minecraft.world.level.block.entity.BlockEntityType;

public class BoneCarverBlock extends OreMachineBlock<BoneCarverBlockEntity> {

	public BoneCarverBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected int minimumSpeed() {
		return BoneCarverBlockEntity.MIN_SPEED;
	}

	@Override
	protected String descriptionKey() {
		return "tooltip.mineralworks.bone_carver";
	}

	@Override
	public Class<BoneCarverBlockEntity> getBlockEntityClass() {
		return BoneCarverBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends BoneCarverBlockEntity> getBlockEntityType() {
		return MineralWorksMod.BONE_CARVER_BE.get();
	}
}
