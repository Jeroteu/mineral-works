package com.mineralworks.planner;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.mineralworks.MineralWorksMod;
import com.mineralworks.OreRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * Production planner maths. Builds an index "item -> ways to make it" from the recipes the client knows about
 * (Mineral Works machines, furnace recipes, hand crafting and every Create-style processing recipe, including those of
 * other add-ons that build on Create's processing recipe class) and works out how many machines and how many raw items
 * per minute a target rate needs.
 *
 * <p>Times: Mineral Works machines use work / (RPM / 16) exactly. Create-style recipes use the recipe's own duration,
 * or an estimate when the recipe has none (real Create machines also depend on their speed, so these are estimates).
 * Hand crafting is instant. Fluids other than lava are not counted.
 */
public final class PlannerModel {

	public static final TagKey<Item> RAW = TagKey.create(Registries.ITEM,
		ResourceLocation.fromNamespaceAndPath(MineralWorksMod.ID, "planner_raw"));

	public record Part(Item item, double count) {
	}

	/** One way to make one item. */
	public static final class Step {
		public final String id;
		public final Component machine;
		/** Work units for Mineral Works machines (0 = use {@link #fixedSeconds}). */
		public final double work;
		public final double fixedSeconds;
		public final int minRpm;
		public final List<Part> inputs;
		public final Item output;
		public final double outputPerCycle;
		public final double lava;
		public final int group;

		Step(String id, Component machine, double work, double fixedSeconds, int minRpm, List<Part> inputs, Item output,
			double outputPerCycle, double lava, int group) {
			this.id = id;
			this.machine = machine;
			this.work = work;
			this.fixedSeconds = fixedSeconds;
			this.minRpm = minRpm;
			this.inputs = inputs;
			this.output = output;
			this.outputPerCycle = outputPerCycle;
			this.lava = lava;
			this.group = group;
		}
	}

	public static final class Line {
		public final Step step;
		public double cyclesPerMin;
		public double outPerMin;

		Line(Step step) {
			this.step = step;
		}
	}

	public static final class Result {
		public final Map<String, Line> lines = new LinkedHashMap<>();
		public final Map<Item, Double> raw = new LinkedHashMap<>();
		public double lava;
	}

	public final Map<Item, List<Step>> byOutput = new HashMap<>();

	private void add(Step step) {
		if (step.output == Items.AIR || step.outputPerCycle <= 0)
			return;
		byOutput.computeIfAbsent(step.output, k -> new ArrayList<>()).add(step);
	}

	public static double cycleSeconds(Step s, int rpm) {
		return s.work > 0 ? 0.8 * s.work / Math.max(1, rpm) : s.fixedSeconds;
	}

	public static int minRpmOf(String machine) {
		return switch (machine) {
			case "ore_roaster", "diamond_compactor", "yield_chamber" -> 128;
			case "deep_press" -> 256;
			case "bone_carver" -> 64;
			default -> 0;
		};
	}

	private static Optional<Item> item(String id) {
		return BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id));
	}

	// ------------------------------------------------------------------ building the index

	public static PlannerModel build(Level level) {
		PlannerModel model = new PlannerModel();
		RecipeManager rm = level.getRecipeManager();

		// Mineral Works machines (data driven)
		for (RecipeHolder<OreRecipe> holder : rm.getAllRecipesFor(MineralWorksMod.MACHINE_RECIPE_TYPE.get())) {
			OreRecipe r = holder.value();
			List<Part> in = new ArrayList<>();
			for (OreRecipe.In i : r.inputs())
				in.add(new Part(i.item(), i.count()));
			// refunds come back: subtract the expected amount (one of them, picked at random)
			if (!r.refunds().isEmpty() && r.refundChance() > 0) {
				double share = r.refundChance() / r.refunds().size();
				List<Part> adjusted = new ArrayList<>();
				for (Part p : in) {
					double back = 0;
					for (OreRecipe.In refund : r.refunds())
						if (refund.item() == p.item())
							back += share * refund.count();
					adjusted.add(new Part(p.item(), Math.max(0.01, p.count() - back)));
				}
				in = adjusted;
			}
			double out = r.count() + r.bonusChance() * r.bonusCount();
			model.add(new Step(holder.id().toString(),
				Component.translatable("block.mineralworks." + r.machine()), r.work(), 0, minRpmOf(r.machine()), in,
				r.output(), out, r.lava(), 0));
		}

		// the three older machines are not data driven
		Optional<Item> roseQuartz = item("create:rose_quartz");
		Optional<Item> polished = item("create:polished_rose_quartz");
		Component polisher = Component.translatable("block.mineralworks.rose_quartz_polisher");
		if (roseQuartz.isPresent() && polished.isPresent()) {
			model.add(new Step("mineralworks:builtin/polish_rose_quartz", polisher, 200, 0, 0,
				List.of(new Part(roseQuartz.get(), 1)), polished.get(), 1, 0, 0));
			model.add(new Step("mineralworks:builtin/polish_nether_quartz", polisher, 400, 0, 0,
				List.of(new Part(Items.QUARTZ, 1), new Part(Items.REDSTONE, 1)), polished.get(), 1, 0, 0));
		}
		model.add(new Step("mineralworks:builtin/synthesize_redstone",
			Component.translatable("block.mineralworks.redstone_synthesizer"), 600, 0, 0,
			List.of(new Part(Items.COBBLESTONE, 1), new Part(Items.IRON_NUGGET, 1)), Items.REDSTONE, 4, 250, 0));
		model.add(new Step("mineralworks:builtin/infuse_glowstone",
			Component.translatable("block.mineralworks.glowstone_infuser"), 300, 0, 0,
			List.of(new Part(Items.REDSTONE, 1), new Part(Items.GOLD_NUGGET, 1)), Items.GLOWSTONE_DUST, 2, 125, 0));

		// everything else the game knows
		for (RecipeType<?> type : BuiltInRegistries.RECIPE_TYPE) {
			ResourceLocation typeId = BuiltInRegistries.RECIPE_TYPE.getKey(type);
			if (typeId == null || typeId.getNamespace().equals(MineralWorksMod.ID))
				continue;
			try {
				indexType(model, level, rm, type, typeId);
			} catch (RuntimeException e) {
				// a broken third-party recipe type must never break the planner
			}
		}

		for (List<Step> list : model.byOutput.values())
			list.sort(Comparator.<Step>comparingInt(s -> s.group).thenComparing(s -> s.id));
		return model;
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	private static void indexType(PlannerModel model, Level level, RecipeManager rm, RecipeType<?> type,
		ResourceLocation typeId) {
		boolean smelting = typeId.getPath().equals("smelting") || typeId.getPath().equals("blasting");
		List<RecipeHolder<?>> all = (List) rm.getAllRecipesFor((RecipeType) type);
		for (RecipeHolder<?> holder : all) {
			Recipe<?> recipe = holder.value();
			String id = holder.id().toString();
			if (recipe instanceof ProcessingRecipe<?, ?> pr) {
				List<Part> in = parts(pr.getIngredients());
				if (in == null)
					continue;
				double seconds = pr.getProcessingDuration() > 0 ? pr.getProcessingDuration() / 20.0 : 2.0;
				for (ProcessingOutput out : pr.getRollableResults()) {
					ItemStack stack = out.getStack();
					if (stack.isEmpty())
						continue;
					model.add(new Step(id + "#" + stack.getItem(), Component.literal(pretty(typeId)), 0, seconds, 0, in,
						stack.getItem(), stack.getCount() * out.getChance(), 0, 1));
				}
			} else if (smelting && recipe instanceof AbstractCookingRecipe cook) {
				List<Part> in = parts(cook.getIngredients());
				ItemStack result = cook.getResultItem(level.registryAccess());
				if (in == null || result.isEmpty())
					continue;
				model.add(new Step(id, Component.literal(typeId.getPath().equals("blasting") ? "Blast Furnace" : "Furnace"),
					0, cook.getCookingTime() / 20.0, 0, in, result.getItem(), result.getCount(), 0, 2));
			} else if (recipe instanceof CraftingRecipe craft) {
				List<Part> in = parts(craft.getIngredients());
				ItemStack result = craft.getResultItem(level.registryAccess());
				if (in == null || result.isEmpty())
					continue;
				boolean selfUse = false;
				for (Part p : in)
					if (p.item() == result.getItem())
						selfUse = true;
				if (selfUse)
					continue;
				model.add(new Step(id, Component.literal("Crafting (by hand)"), 0, 0, 0, in, result.getItem(),
					result.getCount(), 0, 3));
			}
		}
	}

	/** Merges ingredients into item counts; null when an ingredient has no usable item (recipe is skipped). */
	private static List<Part> parts(List<Ingredient> ingredients) {
		Map<Item, Double> counts = new LinkedHashMap<>();
		for (Ingredient ingredient : ingredients) {
			if (ingredient.isEmpty())
				continue;
			ItemStack[] options = ingredient.getItems();
			if (options.length == 0)
				return null;
			counts.merge(options[0].getItem(), 1.0, Double::sum);
		}
		if (counts.isEmpty())
			return null;
		List<Part> list = new ArrayList<>();
		counts.forEach((item, count) -> list.add(new Part(item, count)));
		return list;
	}

	private static String pretty(ResourceLocation id) {
		String path = id.getPath().replace('_', ' ');
		String name = path.isEmpty() ? path : Character.toUpperCase(path.charAt(0)) + path.substring(1);
		return id.getNamespace().equals("create") ? name : name + " (" + id.getNamespace() + ")";
	}

	// ------------------------------------------------------------------ calculating

	public static boolean isRaw(Item item) {
		return new ItemStack(item).is(RAW);
	}

	/** Recipes that can make {@code item} without needing the item itself again. */
	public List<Step> optionsFor(Item item) {
		return byOutput.getOrDefault(item, List.of());
	}

	public Result calc(Item target, double perMin, int pick) {
		Result result = new Result();
		need(target, perMin, new HashSet<>(), 0, pick, result);
		return result;
	}

	private void need(Item item, double perMin, Set<Item> path, int depth, int pick, Result result) {
		List<Step> usable = new ArrayList<>();
		if (depth <= 12 && !(depth > 0 && isRaw(item)))
			for (Step s : optionsFor(item)) {
				boolean loops = false;
				for (Part p : s.inputs)
					if (path.contains(p.item()) || p.item() == item)
						loops = true;
				if (!loops)
					usable.add(s);
			}
		if (usable.isEmpty()) {
			result.raw.merge(item, perMin, Double::sum);
			return;
		}
		Step step = usable.get(depth == 0 ? Math.floorMod(pick, usable.size()) : 0);
		double cycles = perMin / step.outputPerCycle;
		Line line = result.lines.computeIfAbsent(step.id + ">" + item, k -> new Line(step));
		line.cyclesPerMin += cycles;
		line.outPerMin += perMin;
		result.lava += cycles * step.lava;
		path.add(item);
		for (Part p : step.inputs)
			need(p.item(), cycles * p.count(), path, depth + 1, pick, result);
		path.remove(item);
	}

	/** Number of different recipes for the target (for the "next recipe" button). */
	public int optionCount(Item item) {
		return Math.max(1, optionsFor(item).size());
	}
}
