package com.mineralworks;

import net.minecraft.world.level.block.entity.BlockEntityType;

public class YieldChamberBlock extends OreMachineBlock<YieldChamberBlockEntity> {

	public YieldChamberBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected int minimumSpeed() {
		return YieldChamberBlockEntity.MIN_SPEED;
	}

	@Override
	protected String descriptionKey() {
		return "tooltip.mineralworks.yield_chamber";
	}

	@Override
	public Class<YieldChamberBlockEntity> getBlockEntityClass() {
		return YieldChamberBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends YieldChamberBlockEntity> getBlockEntityType() {
		return MineralWorksMod.YIELD_CHAMBER_BE.get();
	}
}
