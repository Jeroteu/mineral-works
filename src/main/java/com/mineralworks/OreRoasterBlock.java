package com.mineralworks;

import net.minecraft.world.level.block.entity.BlockEntityType;

public class OreRoasterBlock extends OreMachineBlock<OreRoasterBlockEntity> {

	public OreRoasterBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected int minimumSpeed() {
		return OreRoasterBlockEntity.MIN_SPEED;
	}

	@Override
	protected String descriptionKey() {
		return "tooltip.mineralworks.ore_roaster";
	}

	@Override
	public Class<OreRoasterBlockEntity> getBlockEntityClass() {
		return OreRoasterBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends OreRoasterBlockEntity> getBlockEntityType() {
		return MineralWorksMod.ORE_ROASTER_BE.get();
	}
}
