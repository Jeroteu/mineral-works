package com.mineralworks.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.mineralworks.planner.PlannerModel;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The Production Planner: choose an item and a rate (items per minute) and it lists the machines needed and the raw
 * items per minute, like Satisfactory's calculators. Everything is computed from the recipes the client has.
 */
public class PlannerScreen extends Screen {

	private static final int[] RPMS = { 64, 128, 256, 512 };

	private record Row(ItemStack icon, Component text, int color) {
	}

	private PlannerModel model;
	private List<Item> allOutputs = new ArrayList<>();
	private final List<Item> matches = new ArrayList<>();
	private EditBox search;
	private EditBox rate;
	private Button rpmButton;
	private Button recipeButton;
	private Item target = Items.DIAMOND;
	private int rpmIndex = 2;
	private int pick = 0;
	private int scroll = 0;
	private final List<Row> rows = new ArrayList<>();

	public PlannerScreen() {
		super(Component.literal("Production Planner"));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	protected void init() {
		if (model == null && minecraft != null && minecraft.level != null) {
			model = PlannerModel.build(minecraft.level);
			allOutputs = new ArrayList<>(model.byOutput.keySet());
			allOutputs.sort((a, b) -> a.getDescription().getString().compareToIgnoreCase(b.getDescription().getString()));
			if (!model.byOutput.containsKey(target) && !allOutputs.isEmpty())
				target = allOutputs.get(0);
		}
		int left = width / 2 - 150;
		search = new EditBox(font, left, 24, 150, 18, Component.literal("Search"));
		search.setHint(Component.literal("Search an item..."));
		search.setResponder(this::onSearch);
		addRenderableWidget(search);

		rate = new EditBox(font, left + 156, 24, 44, 18, Component.literal("Per minute"));
		rate.setFilter(s -> s.matches("[0-9]{0,6}(\\.[0-9]{0,2})?"));
		rate.setValue("60");
		rate.setResponder(s -> recompute());
		addRenderableWidget(rate);

		rpmButton = Button.builder(Component.empty(), b -> {
			rpmIndex = (rpmIndex + 1) % RPMS.length;
			updateButtons();
			recompute();
		}).bounds(left + 204, 23, 50, 20).build();
		addRenderableWidget(rpmButton);

		recipeButton = Button.builder(Component.empty(), b -> {
			pick++;
			updateButtons();
			recompute();
		}).bounds(left + 258, 23, 42, 20).build();
		addRenderableWidget(recipeButton);

		updateButtons();
		recompute();
	}

	private void updateButtons() {
		rpmButton.setMessage(Component.literal(RPMS[rpmIndex] + " RPM"));
		int options = model == null ? 1 : model.optionCount(target);
		recipeButton.setMessage(Component.literal("#" + (Math.floorMod(pick, options) + 1) + "/" + options));
	}

	private void onSearch(String text) {
		matches.clear();
		String q = text.trim().toLowerCase(Locale.ROOT);
		if (!q.isEmpty())
			for (Item item : allOutputs) {
				if (item.getDescription().getString().toLowerCase(Locale.ROOT).contains(q)) {
					matches.add(item);
					if (matches.size() >= 8)
						break;
				}
			}
	}

	private double rateValue() {
		try {
			double v = Double.parseDouble(rate.getValue());
			return v > 0 ? v : 0;
		} catch (NumberFormatException e) {
			return 0;
		}
	}

	private static String fmt(double v) {
		return v >= 100 ? String.format(Locale.ROOT, "%.0f", v) : String.format(Locale.ROOT, "%.1f", v);
	}

	private void recompute() {
		rows.clear();
		scroll = 0;
		if (model == null)
			return;
		double perMin = rateValue();
		int rpm = RPMS[rpmIndex];
		rows.add(new Row(new ItemStack(target), Component.literal("Target: " + fmt(perMin) + " x ")
			.append(target.getDescription()).append(" per minute"), 0xFFFFFF));
		if (perMin <= 0)
			return;
		PlannerModel.Result result = model.calc(target, perMin, pick);

		rows.add(new Row(ItemStack.EMPTY, Component.literal("Machines (at " + rpm + " RPM)"), 0xFFD27F));
		for (PlannerModel.Line line : result.lines.values()) {
			PlannerModel.Step s = line.step;
			double seconds = PlannerModel.cycleSeconds(s, rpm);
			Component text;
			int color = 0xFFFFFF;
			if (seconds <= 0) {
				text = Component.literal("").append(s.machine).append(": " + fmt(line.outPerMin) + " / min ")
					.append(s.output.getDescription());
				color = 0xAAAAAA;
			} else {
				double machines = line.cyclesPerMin * seconds / 60.0;
				text = Component.literal(fmt(machines) + " (" + (int) Math.ceil(machines - 1e-9) + ") x ").append(s.machine)
					.append(" -> " + fmt(line.outPerMin) + " / min ").append(s.output.getDescription());
				if (s.minRpm > rpm) {
					text = text.copy().append("  needs " + s.minRpm + "+ RPM");
					color = 0xFF6060;
				}
			}
			rows.add(new Row(new ItemStack(s.output), text, color));
		}
		rows.add(new Row(ItemStack.EMPTY, Component.literal("Raw items per minute"), 0xFFD27F));
		for (var entry : result.raw.entrySet())
			rows.add(new Row(new ItemStack(entry.getKey()),
				Component.literal(fmt(entry.getValue()) + " x ").append(entry.getKey().getDescription()), 0xFFFFFF));
		if (result.lava > 0)
			rows.add(new Row(new ItemStack(Items.LAVA_BUCKET), Component.literal(
				"Lava: " + fmt(result.lava) + " mB / min (" + fmt(result.lava / 1000.0) + " buckets)"), 0xFFB060));
		rows.add(new Row(ItemStack.EMPTY, Component.literal(
			"Machines: the number in brackets is rounded up. Create times are estimates; Mineral Works times are exact."),
			0x888888));
	}

	// ------------------------------------------------------------------ input

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (!matches.isEmpty() && search != null) {
			int left = width / 2 - 150;
			for (int i = 0; i < matches.size(); i++) {
				int y = 44 + i * 18;
				if (mouseX >= left && mouseX <= left + 150 && mouseY >= y && mouseY < y + 18) {
					target = matches.get(i);
					pick = 0;
					search.setValue("");
					matches.clear();
					updateButtons();
					recompute();
					return true;
				}
			}
		}
		return super.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		int visible = (height - 60) / 14;
		int max = Math.max(0, rows.size() - visible);
		scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(scrollY)));
		return true;
	}

	// ------------------------------------------------------------------ drawing

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		super.render(g, mouseX, mouseY, partialTick);
		int left = width / 2 - 150;
		g.drawString(font, title, left, 8, 0xFFFFFF, false);
		g.drawString(font, Component.literal("per min"), left + 156, 12, 0xAAAAAA, false);

		int top = 52;
		g.fill(left - 4, top - 4, left + 304, height - 6, 0xB0000000);
		int visible = (height - 60) / 14;
		for (int i = 0; i < visible && i + scroll < rows.size(); i++) {
			Row row = rows.get(i + scroll);
			int y = top + i * 14;
			int x = left;
			if (!row.icon().isEmpty()) {
				g.pose().pushPose();
				g.pose().translate(x, y - 2, 0);
				g.pose().scale(0.75f, 0.75f, 1f);
				g.renderItem(row.icon(), 0, 0);
				g.pose().popPose();
			}
			g.drawString(font, row.text(), x + 14, y, row.color(), false);
		}
		if (rows.size() > visible)
			g.drawString(font, Component.literal("scroll for more"), left + 230, height - 16, 0x777777, false);

		// search results on top of everything
		for (int i = 0; i < matches.size(); i++) {
			int y = 44 + i * 18;
			g.pose().pushPose();
			g.pose().translate(0, 0, 200);
			g.fill(left, y, left + 150, y + 18, 0xFF202020);
			g.renderItem(new ItemStack(matches.get(i)), left + 1, y + 1);
			g.drawString(font, matches.get(i).getDescription(), left + 20, y + 5, 0xFFFFFF, false);
			g.pose().popPose();
		}
	}
}
