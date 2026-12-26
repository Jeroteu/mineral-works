package com.mineralworks;

import net.minecraft.world.level.block.entity.BlockEntityType;

public class DiamondCompactorBlock extends OreMachineBlock<DiamondCompactorBlockEntity> {

	public DiamondCompactorBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected int minimumSpeed() {
		return DiamondCompactorBlockEntity.MIN_SPEED;
	}

	@Override
	protected String descriptionKey() {
		return "tooltip.mineralworks.diamond_compactor";
	}

	@Override
	public Class<DiamondCompactorBlockEntity> getBlockEntityClass() {
		return DiamondCompactorBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends DiamondCompactorBlockEntity> getBlockEntityType() {
		return MineralWorksMod.DIAMOND_COMPACTOR_BE.get();
	}
}
