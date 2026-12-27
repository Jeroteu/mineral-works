package com.mineralworks.rei;

import java.util.ArrayList;
import java.util.List;

import com.mineralworks.MineralWorksMod;
import com.mineralworks.OreRecipe;

import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import me.shedaniel.rei.api.common.util.EntryStacks;
import me.shedaniel.rei.forge.REIPluginClient;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

/** Native REI support: one category per machine. Only loaded when REI is installed. */
@REIPluginClient
public class MineralWorksRei implements REIClientPlugin {

	private static final String[] MACHINES = { "ore_roaster", "deep_press", "diamond_compactor", "bone_carver" };

	private static CategoryIdentifier<MachineDisplay> idOf(String machine) {
		return CategoryIdentifier.of(MineralWorksMod.ID, machine);
	}

	private static ItemStack iconOf(String machine) {
		return new ItemStack(switch (machine) {
			case "ore_roaster" -> MineralWorksMod.ORE_ROASTER_ITEM.get();
			case "deep_press" -> MineralWorksMod.DEEP_PRESS_ITEM.get();
			case "diamond_compactor" -> MineralWorksMod.DIAMOND_COMPACTOR_ITEM.get();
			default -> MineralWorksMod.BONE_CARVER_ITEM.get();
		});
	}

	private static int minRpm(String machine) {
		return switch (machine) {
			case "deep_press" -> 256;
			case "bone_carver" -> 64;
			default -> 128;
		};
	}

	@Override
	public void registerCategories(CategoryRegistry registry) {
		for (String machine : MACHINES) {
			registry.add(new MachineCategory(machine));
			registry.addWorkstations(idOf(machine), EntryStacks.of(iconOf(machine)));
		}
	}

	@Override
	public void registerDisplays(DisplayRegistry registry) {
		List<RecipeHolder<OreRecipe>> all = registry.getRecipeManager()
			.getAllRecipesFor(MineralWorksMod.MACHINE_RECIPE_TYPE.get());
		for (RecipeHolder<OreRecipe> holder : all)
			for (String machine : MACHINES)
				if (holder.value().machine().equals(machine))
					registry.add(new MachineDisplay(machine, holder.value()));
	}

	public static class MachineDisplay extends BasicDisplay {
		final String machine;
		final OreRecipe recipe;

		MachineDisplay(String machine, OreRecipe recipe) {
			super(inputsOf(recipe), outputsOf(recipe));
			this.machine = machine;
			this.recipe = recipe;
		}

		private static List<EntryIngredient> inputsOf(OreRecipe recipe) {
			List<EntryIngredient> list = new ArrayList<>();
			for (OreRecipe.In in : recipe.inputs())
				list.add(EntryIngredients.of(new ItemStack(in.item(), in.count())));
			return list;
		}

		private static List<EntryIngredient> outputsOf(OreRecipe recipe) {
			List<EntryIngredient> list = new ArrayList<>();
			if (recipe.count() > 0 || recipe.bonusChance() > 0)
				list.add(EntryIngredients.of(new ItemStack(recipe.output(), Math.max(1, recipe.count()))));
			for (OreRecipe.In in : recipe.refunds())
				list.add(EntryIngredients.of(new ItemStack(in.item(), in.count())));
			return list;
		}

		@Override
		public CategoryIdentifier<?> getCategoryIdentifier() {
			return idOf(machine);
		}
	}

	private static class MachineCategory implements DisplayCategory<MachineDisplay> {
		private final String machine;

		MachineCategory(String machine) {
			this.machine = machine;
		}

		@Override
		public CategoryIdentifier<? extends MachineDisplay> getCategoryIdentifier() {
			return idOf(machine);
		}

		@Override
		public Component getTitle() {
			return Component.translatable("jei." + MineralWorksMod.ID + "." + machine);
		}

		@Override
		public Renderer getIcon() {
			return EntryStacks.of(iconOf(machine));
		}

		@Override
		public int getDisplayHeight() {
			return 64;
		}

		@Override
		public List<Widget> setupDisplay(MachineDisplay display, Rectangle bounds) {
			List<Widget> widgets = new ArrayList<>();
			widgets.add(Widgets.createRecipeBase(bounds));
			int x = bounds.x + 8;
			int y = bounds.y + 6;
			for (EntryIngredient in : display.getInputEntries()) {
				widgets.add(Widgets.createSlot(new Point(x, y)).entries(in).markInput());
				x += 18;
			}
			widgets.add(Widgets.createArrow(new Point(bounds.x + 80, bounds.y + 7)));
			int outY = bounds.y + 6;
			for (EntryIngredient out : display.getOutputEntries()) {
				widgets.add(Widgets.createSlot(new Point(bounds.x + bounds.width - 26, outY)).entries(out).markOutput());
				outY += 18;
			}
			OreRecipe recipe = display.recipe;
			int ty = bounds.y + 28;
			if (recipe.lava() > 0) {
				widgets.add(Widgets.createLabel(new Point(bounds.x + 8, ty),
					Component.translatable("jei.mineralworks.lava", recipe.lava())).leftAligned().noShadow());
				ty += 10;
			}
			int rpm = minRpm(machine);
			String seconds = String.valueOf(Math.round(recipe.work() / (rpm / 16f) / 20f));
			widgets.add(Widgets.createLabel(new Point(bounds.x + 8, ty),
				Component.translatable("jei.mineralworks.time", seconds, rpm)).leftAligned().noShadow());
			if (recipe.bonusChance() > 0)
				widgets.add(Widgets.createLabel(new Point(bounds.x + 8, ty + 10), Component.translatable(
					"jei.mineralworks.bonus", Math.round(recipe.bonusChance() * 100), recipe.bonusCount()))
					.leftAligned().noShadow());
			return widgets;
		}
	}
}
