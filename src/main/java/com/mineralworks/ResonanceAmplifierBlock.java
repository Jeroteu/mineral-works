package com.mineralworks;

import java.util.List;

import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import net.neoforged.neoforge.items.ItemHandlerHelper;

/** The Resonance Amplifier block: it connects to the kinetic network with a shaft at its bottom, like the machines. */
public class ResonanceAmplifierBlock extends KineticBlock implements IBE<ResonanceAmplifierBlockEntity> {

	private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 16, 16);

	public ResonanceAmplifierBlock(Properties properties) {
		super(properties);
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip,
		TooltipFlag flag) {
		tooltip.add(Component.translatable("tooltip.mineralworks.resonance_amplifier").withStyle(ChatFormatting.GRAY));
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	public Axis getRotationAxis(BlockState state) {
		return Axis.Y;
	}

	@Override
	public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
		return face == Direction.DOWN;
	}

	@Override
	public boolean hideStressImpact() {
		return true;
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
		Player player, InteractionHand hand, BlockHitResult hitResult) {
		if (stack.isEmpty())
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		ResonanceAmplifierBlockEntity probe = getBlockEntity(level, pos);
		if (probe == null || !probe.isAccepted(stack))
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		if (level.isClientSide)
			return ItemInteractionResult.SUCCESS;

		withBlockEntityDo(level, pos, be -> {
			ItemStack remaining = ItemHandlerHelper.insertItemStacked(be.capability, stack.copy(), false);
			if (remaining.getCount() != stack.getCount() && !player.isCreative())
				player.setItemInHand(hand, remaining);
			be.setChanged();
			be.sendData();
		});
		return ItemInteractionResult.SUCCESS;
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return false;
	}

	@Override
	public Class<ResonanceAmplifierBlockEntity> getBlockEntityClass() {
		return ResonanceAmplifierBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends ResonanceAmplifierBlockEntity> getBlockEntityType() {
		return MineralWorksMod.RESONANCE_AMPLIFIER_BE.get();
	}
}
