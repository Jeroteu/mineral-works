package com.mineralworks;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * One recipe of a Mineral Works machine. It is a normal data-driven recipe (type {@code mineralworks:machine}), so it
 * lives in a JSON file under {@code data/<namespace>/recipe/} and can be changed or added by datapacks and modpacks.
 *
 * @param machine      which machine runs it: ore_roaster, deep_press, diamond_compactor or bone_carver
 * @param inputs       items consumed
 * @param lava         mB of lava consumed
 * @param work         work units needed (the machine does |RPM| / 16 units per tick)
 * @param output       item produced
 * @param count        guaranteed amount produced
 * @param bonusChance  chance (0..1) of {@code bonusCount} extra items
 * @param bonusCount   amount of the bonus
 * @param refunds      possible refunds of inputs; when the refund roll succeeds, ONE of them is picked at random
 * @param refundChance chance (0..1) that a refund is given back into the machine's inputs
 * @param boostable   whether a Yield Chamber next to the machine may multiply the output (false for netherite and the
 *                    upkeep items of the endgame machines)
 */
public record OreRecipe(String machine, List<In> inputs, int lava, int work, Item output, int count,
	float bonusChance, int bonusCount, List<In> refunds, float refundChance, boolean boostable) implements Recipe<RecipeInput> {

	public record In(Item item, int count) {
	}

	public static In in(Item item, int count) {
		return new In(item, count);
	}

	public int maxOutput() {
		return count + (bonusChance > 0 ? bonusCount : 0);
	}

	// ------------------------------------------------------------------ Recipe plumbing (never used for crafting)

	/** Machine recipes are not looked up by an inventory, so the input is always empty. */
	public static final RecipeInput NO_INPUT = new RecipeInput() {
		@Override
		public ItemStack getItem(int index) {
			return ItemStack.EMPTY;
		}

		@Override
		public int size() {
			return 0;
		}
	};

	@Override
	public boolean matches(RecipeInput input, Level level) {
		return false;
	}

	@Override
	public ItemStack assemble(RecipeInput input, HolderLookup.Provider registries) {
		return getResultItem(registries);
	}

	@Override
	public boolean canCraftInDimensions(int width, int height) {
		return true;
	}

	@Override
	public ItemStack getResultItem(HolderLookup.Provider registries) {
		return new ItemStack(output, Math.max(1, count));
	}

	@Override
	public boolean isSpecial() {
		return true; // keeps it out of the recipe book
	}

	@Override
	public RecipeSerializer<?> getSerializer() {
		return MineralWorksMod.MACHINE_RECIPE_SERIALIZER.get();
	}

	@Override
	public RecipeType<?> getType() {
		return MineralWorksMod.MACHINE_RECIPE_TYPE.get();
	}

	// ------------------------------------------------------------------ JSON / network format

	private static final Codec<Item> ITEM = BuiltInRegistries.ITEM.byNameCodec()
		.validate(item -> item == Items.AIR ? DataResult.error(() -> "Unknown item") : DataResult.success(item));

	private static final Codec<In> IN = RecordCodecBuilder.create(i -> i.group(
		ITEM.fieldOf("item").forGetter(In::item),
		Codec.intRange(1, 64).optionalFieldOf("count", 1).forGetter(In::count))
		.apply(i, In::new));

	public static final MapCodec<OreRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
		Codec.STRING.fieldOf("machine").forGetter(OreRecipe::machine),
		IN.listOf().fieldOf("inputs").forGetter(OreRecipe::inputs),
		Codec.intRange(0, 8000).optionalFieldOf("lava", 0).forGetter(OreRecipe::lava),
		Codec.intRange(1, Integer.MAX_VALUE).fieldOf("work").forGetter(OreRecipe::work),
		ITEM.fieldOf("output").forGetter(OreRecipe::output),
		Codec.intRange(0, 64).optionalFieldOf("count", 1).forGetter(OreRecipe::count),
		Codec.floatRange(0f, 1f).optionalFieldOf("bonus_chance", 0f).forGetter(OreRecipe::bonusChance),
		Codec.intRange(0, 64).optionalFieldOf("bonus_count", 0).forGetter(OreRecipe::bonusCount),
		IN.listOf().optionalFieldOf("refunds", List.of()).forGetter(OreRecipe::refunds),
		Codec.floatRange(0f, 1f).optionalFieldOf("refund_chance", 0f).forGetter(OreRecipe::refundChance),
		Codec.BOOL.optionalFieldOf("boostable", true).forGetter(OreRecipe::boostable))
		.apply(i, OreRecipe::new));

	public static class Serializer implements RecipeSerializer<OreRecipe> {
		private static final StreamCodec<RegistryFriendlyByteBuf, OreRecipe> STREAM =
			ByteBufCodecs.fromCodecWithRegistries(CODEC.codec());

		@Override
		public MapCodec<OreRecipe> codec() {
			return CODEC;
		}

		@Override
		public StreamCodec<RegistryFriendlyByteBuf, OreRecipe> streamCodec() {
			return STREAM;
		}
	}
}
