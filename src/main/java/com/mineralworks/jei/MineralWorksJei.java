package com.mineralworks.jei;

import java.util.List;

import com.mineralworks.MineralWorksMod;
import com.mineralworks.OreRecipe;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * Shows the machine recipes in JEI (EMI can read JEI plugins through its own compatibility layer, imperfectly). Only loaded when JEI is installed.
 */
@JeiPlugin
public class MineralWorksJei implements IModPlugin {

	private static final String[] MACHINES = { "ore_roaster", "deep_press", "diamond_compactor", "bone_carver" };

	private static RecipeType<OreRecipe> typeOf(String machine) {
		return RecipeType.create(MineralWorksMod.ID, machine, OreRecipe.class);
	}

	private static ItemStack iconOf(String machine) {
		return new ItemStack(switch (machine) {
			case "ore_roaster" -> MineralWorksMod.ORE_ROASTER_ITEM.get();
			case "deep_press" -> MineralWorksMod.DEEP_PRESS_ITEM.get();
			case "diamond_compactor" -> MineralWorksMod.DIAMOND_COMPACTOR_ITEM.get();
			default -> MineralWorksMod.BONE_CARVER_ITEM.get();
		});
	}

	@Override
	public ResourceLocation getPluginUid() {
		return MineralWorksMod.asResource("jei");
	}

	@Override
	public void registerCategories(IRecipeCategoryRegistration registration) {
		IGuiHelper gui = registration.getJeiHelpers().getGuiHelper();
		for (String machine : MACHINES)
			registration.addRecipeCategories(new MachineCategory(gui, machine));
	}

	@Override
	public void registerRecipes(IRecipeRegistration registration) {
		if (Minecraft.getInstance().level == null)
			return;
		List<RecipeHolder<OreRecipe>> all = Minecraft.getInstance().level.getRecipeManager()
			.getAllRecipesFor(MineralWorksMod.MACHINE_RECIPE_TYPE.get());
		for (String machine : MACHINES)
			registration.addRecipes(typeOf(machine), all.stream()
				.map(RecipeHolder::value)
				.filter(recipe -> recipe.machine().equals(machine))
				.toList());
	}

	@Override
	public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
		for (String machine : MACHINES)
			registration.addRecipeCatalyst(iconOf(machine), typeOf(machine));
	}

	private static class MachineCategory implements IRecipeCategory<OreRecipe> {
		private final String machine;
		private final IDrawable icon;

		MachineCategory(IGuiHelper gui, String machine) {
			this.machine = machine;
			this.icon = gui.createDrawableIngredient(VanillaTypes.ITEM_STACK, iconOf(machine));
		}

		@Override
		public RecipeType<OreRecipe> getRecipeType() {
			return typeOf(machine);
		}

		@Override
		public Component getTitle() {
			return Component.translatable("jei." + MineralWorksMod.ID + "." + machine);
		}

		@Override
		public IDrawable getIcon() {
			return icon;
		}

		public int getWidth() {
			return 150;
		}

		public int getHeight() {
			return 56;
		}

		@Override
		public void setRecipe(IRecipeLayoutBuilder builder, OreRecipe recipe, IFocusGroup focuses) {
			int x = 2;
			for (OreRecipe.In in : recipe.inputs()) {
				builder.addSlot(RecipeIngredientRole.INPUT, x, 4).addItemStack(new ItemStack(in.item(), in.count()));
				x += 18;
			}
			if (recipe.count() > 0 || recipe.bonusChance() > 0)
				builder.addSlot(RecipeIngredientRole.OUTPUT, 130, 4)
					.addItemStack(new ItemStack(recipe.output(), Math.max(1, recipe.count())));
			x = 2;
			for (OreRecipe.In in : recipe.refunds()) {
				builder.addSlot(RecipeIngredientRole.OUTPUT, x, 36).addItemStack(new ItemStack(in.item(), in.count()));
				x += 18;
			}
		}

		@Override
		public void draw(OreRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
			var font = Minecraft.getInstance().font;
			int y = 24;
			if (recipe.lava() > 0) {
				graphics.drawString(font, Component.translatable("jei.mineralworks.lava", recipe.lava()), 2, y, 0xFFB04000, false);
				y += 10;
			}
			int rpm = switch (machine) {
				case "deep_press" -> 256;
				case "bone_carver" -> 64;
				default -> 128;
			};
			String seconds = String.valueOf(Math.round(recipe.work() / (rpm / 16f) / 20f));
			graphics.drawString(font, Component.translatable("jei.mineralworks.time", seconds, rpm), 2, y, 0xFF404040, false);
			if (recipe.bonusChance() > 0)
				graphics.drawString(font, Component.translatable("jei.mineralworks.bonus",
					Math.round(recipe.bonusChance() * 100), recipe.bonusCount()), 56, 36, 0xFF404040, false);
			if (!recipe.refunds().isEmpty())
				graphics.drawString(font, Component.translatable("jei.mineralworks.refund",
					Math.round(recipe.refundChance() * 100)), 56, 46, 0xFF404040, false);
		}
	}
}
