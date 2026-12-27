package com.mineralworks.emi;

import java.util.ArrayList;
import java.util.List;

import com.mineralworks.MineralWorksMod;
import com.mineralworks.OreRecipe;

import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

/** Native EMI support: one category per machine. Only loaded when EMI is installed. */
@EmiEntrypoint
public class MineralWorksEmi implements EmiPlugin {

	private static final String[] MACHINES = { "ore_roaster", "deep_press", "diamond_compactor", "bone_carver" };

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
	public void register(EmiRegistry registry) {
		List<RecipeHolder<OreRecipe>> all = registry.getRecipeManager()
			.getAllRecipesFor(MineralWorksMod.MACHINE_RECIPE_TYPE.get());
		for (String machine : MACHINES) {
			EmiStack icon = EmiStack.of(iconOf(machine));
			EmiRecipeCategory category = new EmiRecipeCategory(MineralWorksMod.asResource(machine), icon);
			registry.addCategory(category);
			registry.addWorkstation(category, icon);
			for (RecipeHolder<OreRecipe> holder : all)
				if (holder.value().machine().equals(machine))
					registry.addRecipe(new MachineRecipe(category, holder.id(), holder.value(), machine));
		}
	}

	private static class MachineRecipe implements EmiRecipe {
		private final EmiRecipeCategory category;
		private final ResourceLocation id;
		private final OreRecipe recipe;
		private final String machine;
		private final List<EmiIngredient> inputs = new ArrayList<>();
		private final List<EmiStack> outputs = new ArrayList<>();

		MachineRecipe(EmiRecipeCategory category, ResourceLocation id, OreRecipe recipe, String machine) {
			this.category = category;
			this.id = id;
			this.recipe = recipe;
			this.machine = machine;
			for (OreRecipe.In in : recipe.inputs())
				inputs.add(EmiStack.of(in.item(), in.count()));
			if (recipe.count() > 0 || recipe.bonusChance() > 0)
				outputs.add(EmiStack.of(recipe.output(), Math.max(1, recipe.count())));
			for (OreRecipe.In in : recipe.refunds())
				outputs.add(EmiStack.of(in.item(), in.count()).setChance(recipe.refundChance()));
		}

		@Override
		public EmiRecipeCategory getCategory() {
			return category;
		}

		@Override
		public ResourceLocation getId() {
			return id;
		}

		@Override
		public List<EmiIngredient> getInputs() {
			return inputs;
		}

		@Override
		public List<EmiStack> getOutputs() {
			return outputs;
		}

		@Override
		public int getDisplayWidth() {
			return 150;
		}

		@Override
		public int getDisplayHeight() {
			return 56;
		}

		@Override
		public void addWidgets(WidgetHolder widgets) {
			int x = 2;
			for (EmiIngredient in : inputs) {
				widgets.addSlot(in, x, 2).recipeContext(this);
				x += 18;
			}
			widgets.addTexture(EmiTexture.EMPTY_ARROW, 100, 3);
			int outY = 2;
			for (EmiStack stack : outputs) {
				widgets.addSlot(stack, 126, outY).recipeContext(this);
				outY += 18;
			}
			int y = 24;
			if (recipe.lava() > 0) {
				widgets.addText(Component.translatable("jei.mineralworks.lava", recipe.lava()), 2, y, 0xB04000, false);
				y += 10;
			}
			int rpm = minRpm(machine);
			String seconds = String.valueOf(Math.round(recipe.work() / (rpm / 16f) / 20f));
			widgets.addText(Component.translatable("jei.mineralworks.time", seconds, rpm), 2, y, 0x404040, false);
			if (recipe.bonusChance() > 0)
				widgets.addText(Component.translatable("jei.mineralworks.bonus", Math.round(recipe.bonusChance() * 100),
					recipe.bonusCount()), 2, 46, 0x404040, false);
			if (!recipe.refunds().isEmpty())
				widgets.addText(Component.translatable("jei.mineralworks.refund", Math.round(recipe.refundChance() * 100)),
					90, 46, 0x404040, false);
		}
	}
}
