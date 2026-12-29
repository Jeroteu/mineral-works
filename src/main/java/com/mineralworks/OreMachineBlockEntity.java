package com.mineralworks;

import java.util.List;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.item.ItemHelper;

import net.createmod.catnip.math.VecHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.wrapper.CombinedInvWrapper;

/**
 * Base of the Ore Roaster and the Deep Press: a recipe-driven kinetic machine with a lava tank. It only runs when it
 * is spun at least {@link #minSpeed()} RPM.
 */
public abstract class OreMachineBlockEntity extends KineticBlockEntity implements AnimatedMachine {

	public static final int LAVA_PER_BUCKET = 1000;
	public static final int LAVA_CAPACITY = 8000;
	public static final int INPUT_SLOTS = 6;

	public final ItemStackHandler inputInv = new ItemStackHandler(INPUT_SLOTS);
	/** Holds a lava bucket until it is emptied into the tank, then the empty bucket until it is taken out. */
	public final ItemStackHandler bucketInv = new ItemStackHandler(1);
	public final ItemStackHandler outputInv = new ItemStackHandler(1);
	public final IItemHandler capability = new MachineInventory();

	public final FluidTank tank = new FluidTank(LAVA_CAPACITY, fluid -> fluid.getFluid().isSame(Fluids.LAVA)) {
		@Override
		protected void onContentsChanged() {
			if (level != null && !level.isClientSide) {
				setChanged();
				sendData();
			}
		}
	};

	/** Remaining work units, or -1 when idle. */
	public int timer = -1;
	/** Id of the recipe being worked on, or null. */
	private ResourceLocation activeRecipe;

	private List<RecipeHolder<OreRecipe>> cachedRecipes = List.of();
	private long cacheTime = Long.MIN_VALUE;

	protected OreMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	/** Which machine this is, as written in the "machine" field of its recipe files. */
	public abstract String machineId();

	/** The recipes of this machine, read from the data-driven recipe files (cached for two seconds). */
	public List<RecipeHolder<OreRecipe>> recipes() {
		if (level == null)
			return List.of();
		long now = level.getGameTime();
		if (now < cacheTime || now - cacheTime > 40) {
			cacheTime = now;
			cachedRecipes = level.getRecipeManager()
				.getAllRecipesFor(MineralWorksMod.MACHINE_RECIPE_TYPE.get())
				.stream()
				.filter(holder -> holder.value().machine().equals(machineId()))
				.sorted(java.util.Comparator.comparing(holder -> holder.id().toString()))
				.toList();
		}
		return cachedRecipes;
	}

	private OreRecipe active() {
		if (activeRecipe == null)
			return null;
		for (RecipeHolder<OreRecipe> holder : recipes())
			if (holder.id().equals(activeRecipe))
				return holder.value();
		return null;
	}

	/** Minimum RPM below which the machine does not run. */
	public abstract int minSpeed();

	// ------------------------------------------------------------------ recipe logic

	public boolean isAccepted(ItemStack stack) {
		if (stack.is(Items.LAVA_BUCKET))
			return true;
		for (RecipeHolder<OreRecipe> holder : recipes())
			for (OreRecipe.In in : holder.value().inputs())
				if (stack.is(in.item()))
					return true;
		return false;
	}

	public int countOf(net.minecraft.world.item.Item item) {
		int total = 0;
		for (int i = 0; i < inputInv.getSlots(); i++) {
			ItemStack s = inputInv.getStackInSlot(i);
			if (s.is(item))
				total += s.getCount();
		}
		return total;
	}

	protected void consume(net.minecraft.world.item.Item item, int amount) {
		for (int i = 0; i < inputInv.getSlots() && amount > 0; i++) {
			ItemStack s = inputInv.getStackInSlot(i);
			if (!s.is(item))
				continue;
			int take = Math.min(amount, s.getCount());
			s.shrink(take);
			amount -= take;
		}
	}

	private boolean canRun(OreRecipe recipe) {
		for (OreRecipe.In in : recipe.inputs())
			if (countOf(in.item()) < in.count())
				return false;
		if (tank.getFluidAmount() < recipe.lava())
			return false;
		ItemStack out = outputInv.getStackInSlot(0);
		return out.isEmpty()
			|| (out.is(recipe.output()) && out.getCount() + recipe.maxOutput() <= out.getMaxStackSize());
	}

	private RecipeHolder<OreRecipe> findRecipe() {
		for (RecipeHolder<OreRecipe> holder : recipes())
			if (canRun(holder.value()))
				return holder;
		return null;
	}

	// ------------------------------------------------------------------ animation

	/** Sound played while working. */
	protected net.minecraft.sounds.SoundEvent workSound() {
		return net.minecraft.sounds.SoundEvents.BLASTFURNACE_FIRE_CRACKLE;
	}

	/** Played on the server when a job finishes. */
	protected SoundEvent finishSound() {
		return SoundEvents.EXPERIENCE_ORB_PICKUP;
	}

	public enum Status {
		WORKING(ChatFormatting.GREEN), TOO_SLOW(ChatFormatting.RED), NO_LAVA(ChatFormatting.GOLD),
		OUTPUT_FULL(ChatFormatting.GOLD), WAITING(ChatFormatting.GRAY), NO_HEAD(ChatFormatting.GOLD);

		public final ChatFormatting color;

		Status(ChatFormatting color) {
			this.color = color;
		}
	}

	/** What the machine is doing right now, also used for the goggle overlay and the "too slow" smoke. */
	/** The machine only works with its head block placed on top. */
	protected boolean hasHead() {
		return MachineHeadBlock.present(level, worldPosition, machineId());
	}

	public Status status() {
		if (!hasHead())
			return Status.NO_HEAD;
		boolean slow = Math.abs(getSpeed()) < minSpeed();
		if (timer >= 0)
			return slow ? Status.TOO_SLOW : Status.WORKING;
		for (RecipeHolder<OreRecipe> holder : recipes()) {
			OreRecipe recipe = holder.value();
			boolean haveItems = true;
			for (OreRecipe.In in : recipe.inputs())
				if (countOf(in.item()) < in.count())
					haveItems = false;
			if (!haveItems)
				continue;
			if (tank.getFluidAmount() < recipe.lava())
				return Status.NO_LAVA;
			if (!canRun(recipe))
				return Status.OUTPUT_FULL;
			return slow ? Status.TOO_SLOW : Status.WORKING;
		}
		return Status.WAITING;
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		super.addToGoggleTooltip(tooltip, isPlayerSneaking);
		Status status = status();
		tooltip.add(Component.literal("    ")
			.append(Component.translatable("tooltip.mineralworks.status." + status.name().toLowerCase()).withStyle(status.color)));
		tooltip.add(Component.literal("    ")
			.append(Component.translatable("tooltip.mineralworks.min_rpm", minSpeed()).withStyle(ChatFormatting.DARK_GRAY)));
		if (lavaFraction() >= 0)
			containedFluidTooltip(tooltip, isPlayerSneaking, tank);
		return true;
	}

	@Override
	public ItemStack displayItem() {
		for (int i = 0; i < inputInv.getSlots(); i++)
			if (!inputInv.getStackInSlot(i).isEmpty())
				return inputInv.getStackInSlot(i);
		return outputInv.getStackInSlot(0);
	}

	@Override
	public float lavaFraction() {
		return tank.getFluidAmount() / (float) LAVA_CAPACITY;
	}

	@Override
	public float progress(float partialTicks) {
		OreRecipe recipe = active();
		if (timer < 0 || recipe == null)
			return -1;
		float total = recipe.work();
		float remaining = timer;
		if (Math.abs(getSpeed()) >= minSpeed())
			remaining -= getProcessingSpeed() * partialTicks;
		return Mth.clamp(1 - remaining / total, 0f, 1f);
	}

	// ------------------------------------------------------------------ ticking

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		behaviours.add(new DirectBeltInputBehaviour(this));
		super.addBehaviours(behaviours);
	}

	public int getProcessingSpeed() {
		return Mth.clamp((int) Math.abs(getSpeed() / 16f), 1, 512);
	}

	@Override
	public void tick() {
		super.tick();

		// Empty a lava bucket into the tank (works even when the machine is not spinning)
		if (!level.isClientSide) {
			ItemStack bucket = bucketInv.getStackInSlot(0);
			if (bucket.is(Items.LAVA_BUCKET) && tank.fill(new FluidStack(Fluids.LAVA, LAVA_PER_BUCKET),
				IFluidHandler.FluidAction.SIMULATE) == LAVA_PER_BUCKET) {
				tank.fill(new FluidStack(Fluids.LAVA, LAVA_PER_BUCKET), IFluidHandler.FluidAction.EXECUTE);
				bucketInv.setStackInSlot(0, new ItemStack(Items.BUCKET));
				setChanged();
				sendData();
			}
		}

		if (!hasHead())
			return;

		// Too slow: the machine pauses (and smokes, so you can see something is wrong)
		if (Math.abs(getSpeed()) < minSpeed()) {
			if (level.isClientSide && getSpeed() != 0 && level.getGameTime() % 10 == 0 && status() == Status.TOO_SLOW)
				level.addParticle(ParticleTypes.SMOKE, worldPosition.getX() + 0.5, worldPosition.getY() + 0.7,
					worldPosition.getZ() + 0.5, 0, 0.04, 0);
			return;
		}

		if (timer < 0) {
			if (level.isClientSide)
				return;
			RecipeHolder<OreRecipe> found = findRecipe();
			if (found == null)
				return;
			activeRecipe = found.id();
			timer = found.value().work();
			sendData();
			return;
		}

		timer -= getProcessingSpeed();

		if (level.isClientSide) {
			spawnParticles();
			extraEffects();
			MachineSounds.working(level, worldPosition, workSound(), getSpeed(), 20, 0.2f);
			return;
		}

		if (timer <= 0)
			finishJob();
	}

	private void finishJob() {
		timer = -1;
		OreRecipe recipe = active();
		activeRecipe = null;
		if (recipe == null || !canRun(recipe)) {
			sendData();
			return;
		}

		for (OreRecipe.In in : recipe.inputs())
			consume(in.item(), in.count());
		tank.drain(recipe.lava(), IFluidHandler.FluidAction.EXECUTE);

		int amount = recipe.count() * boostFactor(recipe);
		if (recipe.bonusChance() > 0 && level.random.nextFloat() < recipe.bonusChance())
			amount += recipe.bonusCount();

		if (amount > 0) {
			ItemStack out = outputInv.getStackInSlot(0);
			int max = new ItemStack(recipe.output()).getMaxStackSize();
			int fits = Math.max(0, Math.min(amount, max - out.getCount()));
			if (out.isEmpty())
				outputInv.setStackInSlot(0, new ItemStack(recipe.output(), fits));
			else
				out.grow(fits);
			// a boosted job can produce more than fits: drop the rest instead of losing it
			if (amount > fits)
				Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1,
					worldPosition.getZ() + 0.5, new ItemStack(recipe.output(), amount - fits));
		}

		// Occasionally some of the expensive inputs survive and go back into the machine
		if (!recipe.refunds().isEmpty() && level.random.nextFloat() < recipe.refundChance()) {
			OreRecipe.In refund = recipe.refunds().get(level.random.nextInt(recipe.refunds().size()));
			ItemStack leftover = ItemHandlerHelper.insertItemStacked(inputInv, new ItemStack(refund.item(), refund.count()), false);
			if (!leftover.isEmpty())
				Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1,
					worldPosition.getZ() + 0.5, leftover);
		}

		level.playSound(null, worldPosition, finishSound(), SoundSource.BLOCKS, 0.4f, 1f);
		setChanged();
		sendData();
	}

	/** Output multiplier from a Yield Chamber next to this machine (1 when there is none or it is not ready). */
	private int boostFactor(OreRecipe recipe) {
		if (this instanceof YieldChamberBlockEntity || !recipe.boostable() || recipe.count() <= 0)
			return 1;
		for (net.minecraft.core.Direction side : net.minecraft.core.Direction.values()) {
			if (level.getBlockEntity(worldPosition.relative(side)) instanceof YieldChamberBlockEntity chamber) {
				int factor = chamber.tryBoost();
				if (factor > 1)
					return factor;
			}
		}
		return 1;
	}

	/** Extra per-machine flavour, picked by machine id so every machine looks and feels different. */
	private void extraEffects() {
		if (getSpeed() == 0 || status() != Status.WORKING)
			return;
		double x = worldPosition.getX() + 0.2 + level.random.nextDouble() * 0.6;
		double y = worldPosition.getY() + 0.75;
		double z = worldPosition.getZ() + 0.2 + level.random.nextDouble() * 0.6;
		switch (machineId()) {
			case "ore_roaster" -> {
				if (level.random.nextInt(8) == 0)
					level.addParticle(ParticleTypes.LAVA, x, y, z, 0, 0, 0);
			}
			case "deep_press" -> {
				if (level.random.nextInt(10) == 0)
					level.addParticle(ParticleTypes.SMOKE, x, y, z, 0, 0.03, 0);
			}
			case "diamond_compactor" -> {
				if (level.random.nextInt(6) == 0)
					level.addParticle(ParticleTypes.END_ROD, x, y, z, 0, 0.02, 0);
			}
			case "bone_carver" -> {
				if (level.random.nextInt(6) == 0)
					level.addParticle(ParticleTypes.CRIT, x, y, z, 0, 0.05, 0);
			}
			default -> {
			}
		}
	}

	private void spawnParticles() {
		ItemStack shown = ItemStack.EMPTY;
		for (int i = 0; i < inputInv.getSlots() && shown.isEmpty(); i++)
			shown = inputInv.getStackInSlot(i);
		if (shown.isEmpty() || level.random.nextInt(2) != 0)
			return;

		Vec3 offset = VecHelper.rotate(new Vec3(0, 0, 0.35f), level.random.nextFloat() * 360, Axis.Y);
		Vec3 center = VecHelper.getCenterOf(worldPosition)
			.add(offset)
			.add(0, 0.05, 0);
		Vec3 motion = VecHelper.rotate(offset, getSpeed() > 0 ? 25 : -25, Axis.Y)
			.subtract(offset)
			.scale(0.5);

		level.addParticle(new ItemParticleOption(ParticleTypes.ITEM, shown), center.x, center.y, center.z, motion.x,
			motion.y + 0.05, motion.z);
		if (level.random.nextInt(3) == 0)
			level.addParticle(ParticleTypes.FLAME, center.x, center.y + 0.1, center.z, 0, 0.03, 0);
	}

	// ------------------------------------------------------------------ lifecycle / saving

	@Override
	public void invalidate() {
		super.invalidate();
		invalidateCapabilities();
	}

	@Override
	public void destroy() {
		super.destroy();
		ItemHelper.dropContents(level, worldPosition, inputInv);
		ItemHelper.dropContents(level, worldPosition, bucketInv);
		ItemHelper.dropContents(level, worldPosition, outputInv);
	}

	@Override
	public void write(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
		compound.putInt("Timer", timer);
		if (activeRecipe != null)
			compound.putString("Recipe", activeRecipe.toString());
		compound.putInt("Lava", tank.getFluidAmount());
		compound.put("InputInventory", inputInv.serializeNBT(registries));
		compound.put("BucketInventory", bucketInv.serializeNBT(registries));
		compound.put("OutputInventory", outputInv.serializeNBT(registries));
		super.write(compound, registries, clientPacket);
	}

	@Override
	protected void read(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
		timer = compound.contains("Timer") ? compound.getInt("Timer") : -1;
		activeRecipe = compound.contains("Recipe") ? ResourceLocation.tryParse(compound.getString("Recipe")) : null;
		int lavaAmount = compound.getInt("Lava");
		tank.setFluid(lavaAmount > 0 ? new FluidStack(Fluids.LAVA, lavaAmount) : FluidStack.EMPTY);
		inputInv.deserializeNBT(registries, compound.getCompound("InputInventory"));
		bucketInv.deserializeNBT(registries, compound.getCompound("BucketInventory"));
		outputInv.deserializeNBT(registries, compound.getCompound("OutputInventory"));
		super.read(compound, registries, clientPacket);
	}

	// ------------------------------------------------------------------ automation

	/** Input slots (any recipe ingredient), a bucket slot (lava bucket in / empty bucket out) and the output. */
	private class MachineInventory extends CombinedInvWrapper {

		MachineInventory() {
			super(inputInv, bucketInv, outputInv);
		}

		private IItemHandler handlerOf(int slot) {
			return getHandlerFromIndex(getIndexForSlot(slot));
		}

		@Override
		public boolean isItemValid(int slot, ItemStack stack) {
			IItemHandler h = handlerOf(slot);
			if (h == inputInv)
				return !stack.is(Items.LAVA_BUCKET) && isAccepted(stack);
			if (h == bucketInv)
				return stack.is(Items.LAVA_BUCKET) && bucketInv.getStackInSlot(0).isEmpty()
					&& tank.getFluidAmount() + LAVA_PER_BUCKET <= LAVA_CAPACITY;
			return false;
		}

		@Override
		public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
			if (!isItemValid(slot, stack))
				return stack;
			return super.insertItem(slot, stack, simulate);
		}

		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate) {
			IItemHandler h = handlerOf(slot);
			if (h == outputInv)
				return super.extractItem(slot, amount, simulate);
			if (h == bucketInv && bucketInv.getStackInSlot(0).is(Items.BUCKET))
				return super.extractItem(slot, amount, simulate);
			return ItemStack.EMPTY;
		}
	}
}
