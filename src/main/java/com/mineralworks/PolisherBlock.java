package com.mineralworks;

import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.content.kinetics.simpleRelays.ICogWheel;
import com.simibubi.create.foundation.block.IBE;

import net.createmod.catnip.data.Iterate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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

import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * The Rose Quartz Polisher. Takes rotation from below (like the Millstone), accepts items from the top, belts,
 * funnels, hoppers, thrown item entities or the player's hand.
 */
public class PolisherBlock extends KineticBlock implements IBE<PolisherBlockEntity>, ICogWheel {

	private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 16, 16);

	public PolisherBlock(Properties properties) {
		super(properties);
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

		// Hand-feeding: quartz / redstone / rose quartz go straight into the machine
		if (!stack.isEmpty()) {
			if (level.isClientSide)
				return PolisherBlockEntity.isAcceptedInput(stack) ? ItemInteractionResult.SUCCESS
					: ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
			if (!PolisherBlockEntity.isAcceptedInput(stack))
				return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

			withBlockEntityDo(level, pos, be -> {
				ItemStack remaining = stack.copy();
				for (int slot = 0; slot < 2 && !remaining.isEmpty(); slot++)
					remaining = be.capability.insertItem(slot, remaining, false);
				if (remaining.getCount() != stack.getCount() && !player.isCreative())
					player.setItemInHand(hand, remaining);
				be.setChanged();
				be.sendData();
			});
			return ItemInteractionResult.SUCCESS;
		}

		if (level.isClientSide)
			return ItemInteractionResult.SUCCESS;

		// Empty hand: take the polished quartz; if there is none, take the inputs back
		withBlockEntityDo(level, pos, be -> {
			boolean emptyOutput = true;
			ItemStackHandler out = be.outputInv;
			ItemStack inOut = out.getStackInSlot(0);
			if (!inOut.isEmpty()) {
				emptyOutput = false;
				player.getInventory().placeItemBackInInventory(inOut);
				out.setStackInSlot(0, ItemStack.EMPTY);
			}
			if (emptyOutput) {
				for (ItemStackHandler inv : new ItemStackHandler[] { be.quartzInv, be.redstoneInv }) {
					player.getInventory().placeItemBackInInventory(inv.getStackInSlot(0));
					inv.setStackInSlot(0, ItemStack.EMPTY);
				}
			}
			be.timer = -1;
			be.setChanged();
			be.sendData();
		});
		return ItemInteractionResult.SUCCESS;
	}

	/** Throw items on the machine to feed it. */
	@Override
	public void updateEntityAfterFallOn(BlockGetter level, Entity entity) {
		super.updateEntityAfterFallOn(level, entity);

		if (entity.level().isClientSide)
			return;
		if (!(entity instanceof ItemEntity itemEntity) || !entity.isAlive())
			return;

		PolisherBlockEntity polisher = null;
		for (BlockPos pos : Iterate.hereAndBelow(entity.blockPosition()))
			if (polisher == null)
				polisher = getBlockEntity(level, pos);
		if (polisher == null)
			return;

		ItemStack remaining = itemEntity.getItem();
		for (int slot = 0; slot < 2 && !remaining.isEmpty(); slot++)
			remaining = polisher.capability.insertItem(slot, remaining, false);

		if (remaining.isEmpty())
			itemEntity.discard();
		else
			itemEntity.setItem(remaining);
	}

	@Override
	public Class<PolisherBlockEntity> getBlockEntityClass() {
		return PolisherBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends PolisherBlockEntity> getBlockEntityType() {
		return MineralWorksMod.POLISHER_BE.get();
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return false;
	}
}
