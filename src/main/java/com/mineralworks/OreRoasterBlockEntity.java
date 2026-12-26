package com.mineralworks;

import static com.mineralworks.OreRecipe.in;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Ore Roaster (brass age, 128 RPM minimum): makes the host rocks tuff and deepslate from farmable materials, and
 * roasts them with lava into raw copper and raw zinc nuggets.
 */
public class OreRoasterBlockEntity extends OreMachineBlockEntity {

	public static final int MIN_SPEED = 128;

	public OreRoasterBlockEntity(BlockPos pos, BlockState state) {
		super(MineralWorksMod.ORE_ROASTER_BE.get(), pos, state);
	}

	@Override
	public int minSpeed() {
		return MIN_SPEED;
	}

	@Override
	public String machineId() {
		return "ore_roaster";
	}
}
