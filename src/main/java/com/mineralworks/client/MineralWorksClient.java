package com.mineralworks.client;

import com.mineralworks.AnimatedMachine;
import com.mineralworks.BoneCarverBlockEntity;
import com.mineralworks.DeepPressBlockEntity;
import com.mineralworks.DiamondCompactorBlockEntity;
import com.mineralworks.InfuserBlockEntity;
import com.mineralworks.MineralWorksMod;
import com.mineralworks.OreRoasterBlockEntity;
import com.mineralworks.PolisherBlockEntity;
import com.mineralworks.ResonanceAmplifierBlockEntity;
import com.mineralworks.SynthesizerBlockEntity;
import com.mineralworks.YieldChamberBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.base.SingleAxisRotatingVisual;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import com.mineralworks.ponder.MineralWorksPonder;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.ponder.foundation.PonderIndex;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * Client-only setup: the spinning wheels (Flywheel instancing) and the animated renderers. Only ever touched when
 * running on the physical client.
 */
public class MineralWorksClient {

	// Spinning wheels (assets/mineralworks/models/block/<machine>/wheel.json)
	public static final PartialModel WHEEL = wheel("rose_quartz_polisher");
	public static final PartialModel SYNTH_WHEEL = wheel("redstone_synthesizer");
	public static final PartialModel INFUSER_WHEEL = wheel("glowstone_infuser");
	public static final PartialModel ROASTER_WHEEL = wheel("ore_roaster");
	public static final PartialModel PRESS_WHEEL = wheel("deep_press");
	public static final PartialModel COMPACTOR_WHEEL = wheel("diamond_compactor");
	public static final PartialModel CARVER_WHEEL = wheel("bone_carver");
	public static final PartialModel YIELD_WHEEL = wheel("yield_chamber");
	public static final PartialModel AMPLIFIER_WHEEL = wheel("resonance_amplifier");

	/** Flat glowing lava surface that rises with the tank level. */
	public static final PartialModel LAVA_LAYER = PartialModel.of(MineralWorksMod.asResource("block/lava_layer"));
	/** Piston head of the Deep Press and the Diamond Compactor, shown in its raised position. */
	public static final PartialModel PISTON_HEAD = PartialModel.of(MineralWorksMod.asResource("block/piston_head"));

	/** Moving parts that live in the head block above each machine. */
	public static final PartialModel PART_POLISHER = part("polisher");
	public static final PartialModel PART_SYNTH = part("synth");
	public static final PartialModel PART_INFUSER = part("infuser");
	public static final PartialModel PART_ROASTER = part("roaster");
	public static final PartialModel PART_YIELD = part("yield");
	public static final PartialModel PART_AMPLIFIER = part("amplifier");

	private static PartialModel part(String name) {
		return PartialModel.of(MineralWorksMod.asResource("block/part_" + name));
	}

	private static PartialModel wheel(String machine) {
		return PartialModel.of(MineralWorksMod.asResource("block/" + machine + "/wheel"));
	}

	public static void init(IEventBus modBus) {
		modBus.addListener(MineralWorksClient::clientSetup);
		modBus.addListener(MineralWorksClient::registerRenderers);
		NeoForge.EVENT_BUS.addListener(MineralWorksClient::itemTooltip);
	}

	/** Adds a short "where does this come from / what is it for" line to every Mineral Works item. */
	private static void itemTooltip(ItemTooltipEvent event) {
		ResourceLocation id = BuiltInRegistries.ITEM.getKey(event.getItemStack().getItem());
		if (!MineralWorksMod.ID.equals(id.getNamespace()))
			return;
		String key = "tooltip.mineralworks.item." + id.getPath();
		if (I18n.exists(key))
			event.getToolTip().add(Component.translatable(key).withStyle(ChatFormatting.GRAY));
	}

	private static <T extends KineticBlockEntity> void visual(BlockEntityType<T> type, PartialModel model) {
		SimpleBlockEntityVisualizer.builder(type)
			.factory(SingleAxisRotatingVisual.<T>of(model))
			.skipVanillaRender(be -> false) // the renderers below draw the items, lava and pistons
			.apply();
	}

	private static void clientSetup(FMLClientSetupEvent event) {
		event.enqueueWork(() -> {
			PonderIndex.addPlugin(new MineralWorksPonder());
			visual(MineralWorksMod.POLISHER_BE.get(), WHEEL);
			visual(MineralWorksMod.SYNTHESIZER_BE.get(), SYNTH_WHEEL);
			visual(MineralWorksMod.INFUSER_BE.get(), INFUSER_WHEEL);
			visual(MineralWorksMod.ORE_ROASTER_BE.get(), ROASTER_WHEEL);
			visual(MineralWorksMod.DEEP_PRESS_BE.get(), PRESS_WHEEL);
			visual(MineralWorksMod.DIAMOND_COMPACTOR_BE.get(), COMPACTOR_WHEEL);
			visual(MineralWorksMod.BONE_CARVER_BE.get(), CARVER_WHEEL);
			visual(MineralWorksMod.YIELD_CHAMBER_BE.get(), YIELD_WHEEL);
			visual(MineralWorksMod.RESONANCE_AMPLIFIER_BE.get(), AMPLIFIER_WHEEL);
		});
	}

	private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
		event.registerBlockEntityRenderer(MineralWorksMod.POLISHER_BE.get(),
			ctx -> new BowlRenderer<PolisherBlockEntity>(ctx, WHEEL, PART_POLISHER, 0));
		event.registerBlockEntityRenderer(MineralWorksMod.SYNTHESIZER_BE.get(),
			ctx -> new BowlRenderer<SynthesizerBlockEntity>(ctx, SYNTH_WHEEL, PART_SYNTH, 1));
		event.registerBlockEntityRenderer(MineralWorksMod.INFUSER_BE.get(),
			ctx -> new BowlRenderer<InfuserBlockEntity>(ctx, INFUSER_WHEEL, PART_INFUSER, 2));
		event.registerBlockEntityRenderer(MineralWorksMod.ORE_ROASTER_BE.get(),
			ctx -> new BowlRenderer<OreRoasterBlockEntity>(ctx, ROASTER_WHEEL, PART_ROASTER, 3));
		event.registerBlockEntityRenderer(MineralWorksMod.DEEP_PRESS_BE.get(), PressRenderer::new);
		event.registerBlockEntityRenderer(MineralWorksMod.DIAMOND_COMPACTOR_BE.get(), CompactorRenderer::new);
		event.registerBlockEntityRenderer(MineralWorksMod.BONE_CARVER_BE.get(), CarverRenderer::new);
		event.registerBlockEntityRenderer(MineralWorksMod.YIELD_CHAMBER_BE.get(),
			ctx -> new BowlRenderer<YieldChamberBlockEntity>(ctx, YIELD_WHEEL, PART_YIELD, 0));
		event.registerBlockEntityRenderer(MineralWorksMod.RESONANCE_AMPLIFIER_BE.get(),
			ctx -> new BowlRenderer<ResonanceAmplifierBlockEntity>(ctx, AMPLIFIER_WHEEL, PART_AMPLIFIER, 4));
	}

	// ------------------------------------------------------------------ shared drawing helpers

	private static void drawItem(ItemStack stack, PoseStack ms, MultiBufferSource buffer, int light, int overlay,
		KineticBlockEntity be) {
		Minecraft.getInstance()
			.getItemRenderer()
			.renderStatic(stack, ItemDisplayContext.FIXED, light, overlay, ms, buffer, be.getLevel(), 0);
	}

	/** Draws the piston head pushed down by {@code depth} (0 raised, 1 fully down). */
	private static void drawPiston(KineticBlockEntity be, float depth, PoseStack ms, MultiBufferSource buffer, int light) {
		CachedBuffers.partial(PISTON_HEAD, be.getBlockState())
			.translate(0, -depth * 3f / 16f, 0)
			.light(light)
			.renderInto(ms, buffer.getBuffer(RenderType.solid()));
	}

	// ------------------------------------------------------------------ renderers

	/**
	 * Every machine: the wheel (fallback when Flywheel is off), a glowing lava surface that rises with the tank, and
	 * the current item lying on the spinning wheel.
	 */
	public static class BowlRenderer<T extends KineticBlockEntity & AnimatedMachine>
		extends KineticBlockEntityRenderer<T> {

		protected final PartialModel wheel;
		/** Moving part in the head block (may be null) and how it moves: 0 spin, 1 bob, 2 bob+spin slow, 3 spin+bob, 4 counter-spin. */
		private final PartialModel accent;
		private final int motion;

		public BowlRenderer(BlockEntityRendererProvider.Context context, PartialModel wheel) {
			this(context, wheel, null, 0);
		}

		public BowlRenderer(BlockEntityRendererProvider.Context context, PartialModel wheel, PartialModel accent,
			int motion) {
			super(context);
			this.wheel = wheel;
			this.accent = accent;
			this.motion = motion;
		}

		@Override
		protected SuperByteBuffer getRotatedModel(T be, BlockState state) {
			return CachedBuffers.partial(wheel, state);
		}

		@Override
		protected void renderSafe(T be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light,
			int overlay) {
			super.renderSafe(be, partialTicks, ms, buffer, light, overlay);

			float lava = be.lavaFraction();
			if (lava > 0)
				CachedBuffers.partial(LAVA_LAYER, be.getBlockState())
					.translate(0, lava * 1.2f / 16f, 0)
					.light(LightTexture.FULL_BRIGHT)
					.renderInto(ms, buffer.getBuffer(RenderType.solid()));

			if (showBowlItem(be, partialTicks)) {
				ItemStack stack = be.displayItem();
				if (!stack.isEmpty()) {
					ms.pushPose();
					ms.translate(0.5, 9.4 / 16.0, 0.5);
					float angle = getAngleForBe(be, be.getBlockPos(), net.minecraft.core.Direction.Axis.Y);
					ms.mulPose(Axis.YP.rotation(angle));
					ms.mulPose(Axis.XP.rotationDegrees(90));
					ms.scale(0.45f, 0.45f, 0.45f);
					drawItem(stack, ms, buffer, light, overlay, be);
					ms.popPose();
				}
			}

			if (accent != null && Math.abs(be.getSpeed()) > 0)
				drawAccent(be, partialTicks, ms, buffer);

			renderExtras(be, partialTicks, ms, buffer, light, overlay);
		}

		private void drawAccent(T be, float partialTicks, PoseStack ms, MultiBufferSource buffer) {
			float angle = getAngleForBe(be, be.getBlockPos(), net.minecraft.core.Direction.Axis.Y);
			float time = (be.getLevel() == null ? 0 : be.getLevel().getGameTime()) + partialTicks;
			float bob = motion == 0 || motion == 4 ? 0 : Mth.sin(time * 0.15f) * 1.5f / 16f;
			if (motion == 4)
				angle = -angle;
			if (motion == 1 || motion == 2)
				angle *= 0.3f;
			CachedBuffers.partial(accent, be.getBlockState())
				.translate(0, bob, 0)
				.rotateCentered(angle, net.minecraft.core.Direction.UP)
				.light(LightTexture.FULL_BRIGHT)
				.renderInto(ms, buffer.getBuffer(RenderType.solid()));
		}

		protected boolean showBowlItem(T be, float partialTicks) {
			return true;
		}

		protected void renderExtras(T be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light,
			int overlay) {}
	}

	/** Deep Press: a heavy piston head that slams down repeatedly while it works. */
	public static class PressRenderer extends BowlRenderer<DeepPressBlockEntity> {

		public PressRenderer(BlockEntityRendererProvider.Context context) {
			super(context, PRESS_WHEEL);
		}

		@Override
		protected void renderExtras(DeepPressBlockEntity be, float partialTicks, PoseStack ms,
			MultiBufferSource buffer, int light, int overlay) {
			drawPiston(be, be.slamDepth(partialTicks), ms, buffer, light);
		}
	}

	/**
	 * Diamond Compactor: the diamond scraps hover in a ring and spin inward as it works, a piston presses them
	 * together, and a diamond appears.
	 */
	public static class CompactorRenderer extends BowlRenderer<DiamondCompactorBlockEntity> {

		public CompactorRenderer(BlockEntityRendererProvider.Context context) {
			super(context, COMPACTOR_WHEEL);
		}

		@Override
		protected boolean showBowlItem(DiamondCompactorBlockEntity be, float partialTicks) {
			return be.progress(partialTicks) < 0;
		}

		@Override
		protected void renderExtras(DiamondCompactorBlockEntity be, float partialTicks, PoseStack ms,
			MultiBufferSource buffer, int light, int overlay) {
			drawPiston(be, be.pressDepth(partialTicks), ms, buffer, light);

			float p = be.progress(partialTicks);
			if (p < 0)
				return;

			if (p < 0.85f) {
				int n = Math.min(DiamondCompactorBlockEntity.SCRAPS_PER_DIAMOND,
					be.countOf(MineralWorksMod.DIAMOND_SCRAP.get()));
				if (n == 0)
					return;
				ItemStack scrap = new ItemStack(MineralWorksMod.DIAMOND_SCRAP.get());
				float c = Mth.clamp(p / 0.75f, 0f, 1f);
				float radius = 0.33f * (1 - c * c);
				float spin = p * 720f;
				for (int i = 0; i < n; i++) {
					float deg = i * 360f / n + spin;
					float rad = (float) Math.toRadians(deg);
					ms.pushPose();
					ms.translate(0.5 + Mth.cos(rad) * radius, 0.60 + 0.03 * Mth.sin(rad * 2 + p * 20), 0.5 + Mth.sin(rad) * radius);
					ms.mulPose(Axis.YP.rotationDegrees(spin * 2 + i * 45f));
					ms.scale(0.28f, 0.28f, 0.28f);
					drawItem(scrap, ms, buffer, LightTexture.FULL_BRIGHT, overlay, be);
					ms.popPose();
				}
			} else {
				// the fused diamond grows in the centre and spins
				float grow = Mth.clamp((p - 0.85f) / 0.1f, 0f, 1f);
				ms.pushPose();
				ms.translate(0.5, 0.58, 0.5);
				ms.mulPose(Axis.YP.rotationDegrees(p * 720f));
				float s = 0.15f + 0.3f * grow;
				ms.scale(s, s, s);
				drawItem(new ItemStack(Items.DIAMOND), ms, buffer, LightTexture.FULL_BRIGHT, overlay, be);
				ms.popPose();
			}
		}
	}

	/** Bone Carver: the bone block spins on the blade and shrinks as it is carved; two bones appear at the end. */
	public static class CarverRenderer extends BowlRenderer<BoneCarverBlockEntity> {

		public CarverRenderer(BlockEntityRendererProvider.Context context) {
			super(context, CARVER_WHEEL);
		}

		@Override
		protected boolean showBowlItem(BoneCarverBlockEntity be, float partialTicks) {
			return be.progress(partialTicks) < 0;
		}

		@Override
		protected void renderExtras(BoneCarverBlockEntity be, float partialTicks, PoseStack ms,
			MultiBufferSource buffer, int light, int overlay) {
			float p = be.progress(partialTicks);
			if (p < 0)
				return;

			float angle = getAngleForBe(be, be.getBlockPos(), net.minecraft.core.Direction.Axis.Y);
			if (p < 0.8f) {
				float scale = 0.55f * (1 - 0.6f * (p / 0.8f));
				ms.pushPose();
				ms.translate(0.5, 0.62, 0.5);
				ms.mulPose(Axis.YP.rotation(angle));
				ms.scale(scale, scale, scale);
				drawItem(new ItemStack(Items.BONE_BLOCK), ms, buffer, light, overlay, be);
				ms.popPose();
			} else {
				float pop = (p - 0.8f) / 0.2f;
				ItemStack bone = new ItemStack(MineralWorksMod.SYNTHETIC_BONE.get());
				for (int i = 0; i < 2; i++) {
					ms.pushPose();
					ms.translate(0.5 + (i == 0 ? -0.14 : 0.14), 0.58 + 0.12 * pop, 0.5);
					ms.mulPose(Axis.YP.rotation(angle * 0.5f + i * 3.14f));
					ms.scale(0.4f, 0.4f, 0.4f);
					drawItem(bone, ms, buffer, light, overlay, be);
					ms.popPose();
				}
			}
		}
	}
}
