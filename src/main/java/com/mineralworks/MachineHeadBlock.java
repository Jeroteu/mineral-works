package com.mineralworks;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The top half of a machine, like Create's press sitting above its basin. A machine base only works while its own
 * head is placed directly on top of it.
 */
public class MachineHeadBlock extends Block {
	private final String machine;

	public MachineHeadBlock(Properties properties, String machine) {
		super(properties);
		this.machine = machine;
	}

	public String machine() {
		return machine;
	}

	/** Is the right head sitting on top of the machine base at {@code basePos}? */
	public static boolean present(Level level, BlockPos basePos, String machine) {
		if (level == null)
			return false;
		BlockState above = level.getBlockState(basePos.above());
		return above.getBlock() instanceof MachineHeadBlock head && head.machine.equals(machine);
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip,
		net.minecraft.world.item.TooltipFlag flag) {
		tooltip.add(Component.translatable("tooltip.mineralworks.head", Component.translatable("block.mineralworks." + machine))
			.withStyle(ChatFormatting.GRAY));
	}
}
