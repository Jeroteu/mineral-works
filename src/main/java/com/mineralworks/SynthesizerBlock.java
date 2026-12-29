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

/** The Redstone Synthesizer: rotation from below, cobblestone + iron nugget + lava in, redstone dust out. */
public class SynthesizerBlock extends KineticBlock implements IBE<SynthesizerBlockEntity>, ICogWheel {

	private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 14, 16);

	public SynthesizerBlock(Properties properties) {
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

		if (!stack.isEmpty()) {
			if (!SynthesizerBlockEntity.isAcceptedInput(stack))
				return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
			if (level.isClientSide)
				return ItemInteractionResult.SUCCESS;

			withBlockEntityDo(level, pos, be -> {
				ItemStack remaining = stack.copy();
				for (int slot = 0; slot < 4 && !remaining.isEmpty(); slot++)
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

		// Empty hand: take the redstone, else the empty bucket, else get the unused inputs back
		withBlockEntityDo(level, pos, be -> {
			ItemStack out = be.outputInv.getStackInSlot(0);
			if (!out.isEmpty()) {
				player.getInventory().placeItemBackInInventory(out);
				be.outputInv.setStackInSlot(0, ItemStack.EMPTY);
			} else {
				for (var inv : new net.neoforged.neoforge.items.ItemStackHandler[] { be.bucketInv, be.cobbleInv,
					be.nuggetInv, be.glowInv }) {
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

	/** Throw cobblestone / iron nuggets / glowstone dust onto the machine to feed it. */
	@Override
	public void updateEntityAfterFallOn(BlockGetter level, Entity entity) {
		super.updateEntityAfterFallOn(level, entity);

		if (entity.level().isClientSide)
			return;
		if (!(entity instanceof ItemEntity itemEntity) || !entity.isAlive())
			return;

		SynthesizerBlockEntity synth = null;
		for (BlockPos pos : Iterate.hereAndBelow(entity.blockPosition()))
			if (synth == null)
				synth = getBlockEntity(level, pos);
		if (synth == null)
			return;

		ItemStack remaining = itemEntity.getItem();
		for (int slot = 0; slot < 4 && !remaining.isEmpty(); slot++)
			remaining = synth.capability.insertItem(slot, remaining, false);
		if (remaining.isEmpty())
			itemEntity.discard();
		else
			itemEntity.setItem(remaining);
	}

	@Override
	public Class<SynthesizerBlockEntity> getBlockEntityClass() {
		return SynthesizerBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends SynthesizerBlockEntity> getBlockEntityType() {
		return MineralWorksMod.SYNTHESIZER_BE.get();
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return false;
	}
}
