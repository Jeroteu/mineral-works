package com.mineralworks;

import java.util.List;

import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.content.kinetics.simpleRelays.ICogWheel;
import com.simibubi.create.foundation.block.IBE;

import net.createmod.catnip.data.Iterate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Shared behaviour of the Ore Roaster and the Deep Press (rotation from below, hand/belt/thrown-item feeding). */
public abstract class OreMachineBlock<T extends OreMachineBlockEntity> extends KineticBlock
	implements IBE<T>, ICogWheel {

	private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 10, 16);

	protected OreMachineBlock(Properties properties) {
		super(properties);
	}

	/** Minimum RPM, shown in the item tooltip. */
	protected abstract int minimumSpeed();

	protected abstract String descriptionKey();

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip,
		TooltipFlag flag) {
		tooltip.add(Component.translatable(descriptionKey()).withStyle(ChatFormatting.GRAY));
		tooltip.add(Component.translatable("tooltip.mineralworks.min_rpm", minimumSpeed()).withStyle(ChatFormatting.GOLD));
		tooltip.add(Component.translatable("tooltip.mineralworks.goggles_hint").withStyle(ChatFormatting.DARK_GRAY));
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
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
		Player player, InteractionHand hand, BlockHitResult hitResult) {

		if (!stack.isEmpty()) {
			T probe = getBlockEntity(level, pos);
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

		if (level.isClientSide)
			return ItemInteractionResult.SUCCESS;

		// Empty hand: take the output; if there is none, take the empty bucket and any unused inputs back
		withBlockEntityDo(level, pos, be -> {
			ItemStack out = be.outputInv.getStackInSlot(0);
			if (!out.isEmpty()) {
				player.getInventory().placeItemBackInInventory(out);
				be.outputInv.setStackInSlot(0, ItemStack.EMPTY);
			} else {
				ItemStack bucket = be.bucketInv.getStackInSlot(0);
				player.getInventory().placeItemBackInInventory(bucket);
				be.bucketInv.setStackInSlot(0, ItemStack.EMPTY);
				ItemStackHandler in = be.inputInv;
				for (int i = 0; i < in.getSlots(); i++) {
					player.getInventory().placeItemBackInInventory(in.getStackInSlot(i));
					in.setStackInSlot(i, ItemStack.EMPTY);
				}
			}
			be.timer = -1;
			be.setChanged();
			be.sendData();
		});
		return ItemInteractionResult.SUCCESS;
	}

	/** Throw items onto the machine to feed it. */
	@Override
	public void updateEntityAfterFallOn(BlockGetter level, Entity entity) {
		super.updateEntityAfterFallOn(level, entity);

		if (entity.level().isClientSide)
			return;
		if (!(entity instanceof ItemEntity itemEntity) || !entity.isAlive())
			return;

		T machine = null;
		for (BlockPos pos : Iterate.hereAndBelow(entity.blockPosition()))
			if (machine == null)
				machine = getBlockEntity(level, pos);
		if (machine == null || !machine.isAccepted(itemEntity.getItem()))
			return;

		ItemStack remaining = ItemHandlerHelper.insertItemStacked(machine.capability, itemEntity.getItem(), false);
		if (remaining.isEmpty())
			itemEntity.discard();
		else
			itemEntity.setItem(remaining);
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return false;
	}
}
