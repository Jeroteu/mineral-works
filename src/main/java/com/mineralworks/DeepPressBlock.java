package com.mineralworks;

import net.minecraft.world.level.block.entity.BlockEntityType;

public class DeepPressBlock extends OreMachineBlock<DeepPressBlockEntity> {

	public DeepPressBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected int minimumSpeed() {
		return DeepPressBlockEntity.MIN_SPEED;
	}

	@Override
	protected String descriptionKey() {
		return "tooltip.mineralworks.deep_press";
	}

	@Override
	public Class<DeepPressBlockEntity> getBlockEntityClass() {
		return DeepPressBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends DeepPressBlockEntity> getBlockEntityType() {
		return MineralWorksMod.DEEP_PRESS_BE.get();
	}
}
