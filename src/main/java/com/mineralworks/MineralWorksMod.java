package com.mineralworks;

import com.mineralworks.client.MineralWorksClient;
import com.simibubi.create.api.stress.BlockStressValues;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(MineralWorksMod.ID)
public class MineralWorksMod {
	public static final String ID = "mineralworks";

	public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
	public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
	public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
		DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ID);
	public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);
	public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, ID);
	public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
		DeferredRegister.create(Registries.RECIPE_SERIALIZER, ID);

	/** Data-driven recipes of the Ore Roaster, Deep Press, Diamond Compactor and Bone Carver. */
	public static final DeferredHolder<RecipeType<?>, RecipeType<OreRecipe>> MACHINE_RECIPE_TYPE =
		RECIPE_TYPES.register("machine", () -> RecipeType.simple(asResource("machine")));
	public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<OreRecipe>> MACHINE_RECIPE_SERIALIZER =
		RECIPE_SERIALIZERS.register("machine", OreRecipe.Serializer::new);

	public static final DeferredBlock<PolisherBlock> POLISHER = BLOCKS.registerBlock("rose_quartz_polisher",
		PolisherBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_PINK)
			.strength(2.0f, 6.0f)
			.sound(SoundType.STONE)
			.requiresCorrectToolForDrops()
			.noOcclusion());

	public static final DeferredItem<net.minecraft.world.item.BlockItem> POLISHER_ITEM =
		ITEMS.registerSimpleBlockItem(POLISHER);

	public static final DeferredBlock<SynthesizerBlock> SYNTHESIZER = BLOCKS.registerBlock("redstone_synthesizer",
		SynthesizerBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.FIRE)
			.strength(2.0f, 6.0f)
			.sound(SoundType.STONE)
			.requiresCorrectToolForDrops()
			.noOcclusion());

	public static final DeferredItem<net.minecraft.world.item.BlockItem> SYNTHESIZER_ITEM =
		ITEMS.registerSimpleBlockItem(SYNTHESIZER);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SynthesizerBlockEntity>> SYNTHESIZER_BE =
		BLOCK_ENTITIES.register("redstone_synthesizer",
			() -> BlockEntityType.Builder.of(SynthesizerBlockEntity::new, SYNTHESIZER.get())
				.build(null));

	public static final DeferredBlock<InfuserBlock> INFUSER = BLOCKS.registerBlock("glowstone_infuser",
		InfuserBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.GOLD)
			.strength(2.0f, 6.0f)
			.sound(SoundType.STONE)
			.requiresCorrectToolForDrops()
			.noOcclusion());

	public static final DeferredItem<net.minecraft.world.item.BlockItem> INFUSER_ITEM =
		ITEMS.registerSimpleBlockItem(INFUSER);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<InfuserBlockEntity>> INFUSER_BE =
		BLOCK_ENTITIES.register("glowstone_infuser",
			() -> BlockEntityType.Builder.of(InfuserBlockEntity::new, INFUSER.get())
				.build(null));

	public static final DeferredBlock<OreRoasterBlock> ORE_ROASTER = BLOCKS.registerBlock("ore_roaster",
		OreRoasterBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_ORANGE)
			.strength(3.0f, 6.0f)
			.sound(SoundType.STONE)
			.requiresCorrectToolForDrops()
			.noOcclusion());

	public static final DeferredItem<net.minecraft.world.item.BlockItem> ORE_ROASTER_ITEM =
		ITEMS.registerSimpleBlockItem(ORE_ROASTER);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<OreRoasterBlockEntity>> ORE_ROASTER_BE =
		BLOCK_ENTITIES.register("ore_roaster",
			() -> BlockEntityType.Builder.of(OreRoasterBlockEntity::new, ORE_ROASTER.get())
				.build(null));

	public static final DeferredBlock<DeepPressBlock> DEEP_PRESS = BLOCKS.registerBlock("deep_press",
		DeepPressBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.DEEPSLATE)
			.strength(4.0f, 8.0f)
			.sound(SoundType.DEEPSLATE)
			.requiresCorrectToolForDrops()
			.noOcclusion());

	public static final DeferredItem<net.minecraft.world.item.BlockItem> DEEP_PRESS_ITEM =
		ITEMS.registerSimpleBlockItem(DEEP_PRESS);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DeepPressBlockEntity>> DEEP_PRESS_BE =
		BLOCK_ENTITIES.register("deep_press",
			() -> BlockEntityType.Builder.of(DeepPressBlockEntity::new, DEEP_PRESS.get())
				.build(null));

	// ---- items (textures drawn for this mod)
	public static final DeferredItem<Item> RAW_COPPER_NUGGET = ITEMS.registerSimpleItem("raw_copper_nugget");
	public static final DeferredItem<Item> RAW_ZINC_NUGGET = ITEMS.registerSimpleItem("raw_zinc_nugget");
	public static final DeferredItem<Item> BONE_CHAR = ITEMS.registerSimpleItem("bone_char");
	public static final DeferredItem<Item> SYNTHETIC_BONE = ITEMS.registerSimpleItem("synthetic_bone");
	public static final DeferredItem<Item> DIAMOND_SCRAP = ITEMS.registerSimpleItem("diamond_scrap");
	public static final DeferredItem<Item> NETHERITE_SCRAP_NUGGET = ITEMS.registerSimpleItem("netherite_scrap_nugget");

	// ---- Diamond Compactor
	public static final DeferredBlock<DiamondCompactorBlock> DIAMOND_COMPACTOR =
		BLOCKS.registerBlock("diamond_compactor", DiamondCompactorBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.DIAMOND)
			.strength(4.0f, 8.0f)
			.sound(SoundType.METAL)
			.requiresCorrectToolForDrops()
			.noOcclusion());

	public static final DeferredItem<net.minecraft.world.item.BlockItem> DIAMOND_COMPACTOR_ITEM =
		ITEMS.registerSimpleBlockItem(DIAMOND_COMPACTOR);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DiamondCompactorBlockEntity>> DIAMOND_COMPACTOR_BE =
		BLOCK_ENTITIES.register("diamond_compactor",
			() -> BlockEntityType.Builder.of(DiamondCompactorBlockEntity::new, DIAMOND_COMPACTOR.get())
				.build(null));

	// ---- Bone Carver
	public static final DeferredBlock<BoneCarverBlock> BONE_CARVER = BLOCKS.registerBlock("bone_carver",
		BoneCarverBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.SAND)
			.strength(2.0f, 6.0f)
			.sound(SoundType.STONE)
			.requiresCorrectToolForDrops()
			.noOcclusion());

	public static final DeferredItem<net.minecraft.world.item.BlockItem> BONE_CARVER_ITEM =
		ITEMS.registerSimpleBlockItem(BONE_CARVER);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BoneCarverBlockEntity>> BONE_CARVER_BE =
		BLOCK_ENTITIES.register("bone_carver",
			() -> BlockEntityType.Builder.of(BoneCarverBlockEntity::new, BONE_CARVER.get())
				.build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PolisherBlockEntity>> POLISHER_BE =
		BLOCK_ENTITIES.register("rose_quartz_polisher",
			() -> BlockEntityType.Builder.of(PolisherBlockEntity::new, POLISHER.get())
				.build(null));

	// ---- endgame: Yield Chamber (output multiplier) and Resonance Amplifier (generator)

	public static final DeferredItem<Item> PRODUCTION_PLANNER = ITEMS.registerItem("production_planner",
		com.mineralworks.planner.PlannerItem::new, new Item.Properties().stacksTo(1));
	public static final DeferredItem<Item> HEAT_CATALYST = ITEMS.registerSimpleItem("heat_catalyst");
	public static final DeferredItem<Item> COOLANT = ITEMS.registerSimpleItem("coolant");
	public static final DeferredItem<Item> RESONANCE_CRYSTAL = ITEMS.registerSimpleItem("resonance_crystal");
	public static final DeferredItem<Item> MINERAL_FLUX = ITEMS.registerSimpleItem("mineral_flux");

	public static final DeferredBlock<YieldChamberBlock> YIELD_CHAMBER = BLOCKS.registerBlock("yield_chamber",
		YieldChamberBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_ORANGE)
			.strength(3.0f, 8.0f)
			.sound(SoundType.METAL)
			.requiresCorrectToolForDrops()
			.noOcclusion());

	public static final DeferredItem<net.minecraft.world.item.BlockItem> YIELD_CHAMBER_ITEM =
		ITEMS.registerSimpleBlockItem(YIELD_CHAMBER);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<YieldChamberBlockEntity>> YIELD_CHAMBER_BE =
		BLOCK_ENTITIES.register("yield_chamber",
			() -> BlockEntityType.Builder.of(YieldChamberBlockEntity::new, YIELD_CHAMBER.get())
				.build(null));

	public static final DeferredBlock<ResonanceAmplifierBlock> RESONANCE_AMPLIFIER = BLOCKS.registerBlock("resonance_amplifier",
		ResonanceAmplifierBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_PURPLE)
			.strength(4.0f, 10.0f)
			.sound(SoundType.METAL)
			.requiresCorrectToolForDrops()
			.noOcclusion());

	public static final DeferredItem<net.minecraft.world.item.BlockItem> RESONANCE_AMPLIFIER_ITEM =
		ITEMS.registerSimpleBlockItem(RESONANCE_AMPLIFIER);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ResonanceAmplifierBlockEntity>> RESONANCE_AMPLIFIER_BE =
		BLOCK_ENTITIES.register("resonance_amplifier",
			() -> BlockEntityType.Builder.of(ResonanceAmplifierBlockEntity::new, RESONANCE_AMPLIFIER.get())
				.build(null));

	public static final DeferredBlock<net.minecraft.world.level.block.Block> AMPLIFIER_COIL = BLOCKS.registerSimpleBlock(
		"amplifier_coil", BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_PURPLE)
			.strength(3.0f, 8.0f)
			.sound(SoundType.METAL)
			.requiresCorrectToolForDrops());

	public static final DeferredItem<net.minecraft.world.item.BlockItem> AMPLIFIER_COIL_ITEM =
		ITEMS.registerSimpleBlockItem(AMPLIFIER_COIL);

	/** The head (top half) of each machine, keyed by machine id. */
	public static final java.util.Map<String, DeferredBlock<MachineHeadBlock>> HEADS = new java.util.LinkedHashMap<>();
	public static final java.util.Map<String, DeferredItem<net.minecraft.world.item.BlockItem>> HEAD_ITEMS =
		new java.util.LinkedHashMap<>();

	static {
		for (String machine : new String[] { "rose_quartz_polisher", "redstone_synthesizer", "glowstone_infuser",
			"ore_roaster", "deep_press", "diamond_compactor", "bone_carver", "yield_chamber", "resonance_amplifier" }) {
			DeferredBlock<MachineHeadBlock> head = BLOCKS.registerBlock(machine + "_head",
				props -> new MachineHeadBlock(props, machine), BlockBehaviour.Properties.of()
					.mapColor(MapColor.METAL)
					.strength(2.0f, 6.0f)
					.sound(SoundType.STONE)
					.requiresCorrectToolForDrops()
					.noOcclusion());
			HEADS.put(machine, head);
			HEAD_ITEMS.put(machine, ITEMS.registerSimpleBlockItem(head));
		}
	}

	public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main",
		() -> CreativeModeTab.builder()
			.title(Component.translatable("itemGroup." + ID))
			.icon(() -> new ItemStack(POLISHER_ITEM.get()))
			.displayItems((params, output) -> {
				output.accept(POLISHER_ITEM.get());
				output.accept(SYNTHESIZER_ITEM.get());
				output.accept(INFUSER_ITEM.get());
				output.accept(ORE_ROASTER_ITEM.get());
				output.accept(DEEP_PRESS_ITEM.get());
				output.accept(DIAMOND_COMPACTOR_ITEM.get());
				output.accept(BONE_CARVER_ITEM.get());
				HEAD_ITEMS.values().forEach(item -> output.accept(item.get()));
				output.accept(PRODUCTION_PLANNER.get());
				output.accept(RAW_COPPER_NUGGET.get());
				output.accept(RAW_ZINC_NUGGET.get());
				output.accept(BONE_CHAR.get());
				output.accept(SYNTHETIC_BONE.get());
				output.accept(DIAMOND_SCRAP.get());
				output.accept(NETHERITE_SCRAP_NUGGET.get());
				output.accept(YIELD_CHAMBER_ITEM.get());
				output.accept(RESONANCE_AMPLIFIER_ITEM.get());
				output.accept(AMPLIFIER_COIL_ITEM.get());
				output.accept(HEAT_CATALYST.get());
				output.accept(COOLANT.get());
				output.accept(RESONANCE_CRYSTAL.get());
				output.accept(MINERAL_FLUX.get());
			})
			.build());

	public MineralWorksMod(IEventBus modBus, ModContainer container) {
		BLOCKS.register(modBus);
		ITEMS.register(modBus);
		BLOCK_ENTITIES.register(modBus);
		TABS.register(modBus);
		RECIPE_TYPES.register(modBus);
		RECIPE_SERIALIZERS.register(modBus);

		modBus.addListener(this::commonSetup);
		modBus.addListener(this::registerCapabilities);

		if (FMLEnvironment.dist == Dist.CLIENT)
			MineralWorksClient.init(modBus);
	}

	private void commonSetup(FMLCommonSetupEvent event) {
		// Tells Create's kinetic network how much stress (in SU at 1 RPM) the polisher costs.
		event.enqueueWork(() -> {
			BlockStressValues.IMPACTS.register(POLISHER.get(), () -> 4.0);
			BlockStressValues.IMPACTS.register(SYNTHESIZER.get(), () -> 4.0);
			BlockStressValues.IMPACTS.register(INFUSER.get(), () -> 4.0);
			// SU per RPM: Roaster 16 (2048 SU at its 128 RPM minimum), Press 32 (8192 SU at 256 RPM),
			// Compactor 16 (2048 SU at 128 RPM), Carver 8 (512 SU at 64 RPM)
			BlockStressValues.IMPACTS.register(ORE_ROASTER.get(), () -> 16.0);
			BlockStressValues.IMPACTS.register(DEEP_PRESS.get(), () -> 32.0);
			BlockStressValues.IMPACTS.register(DIAMOND_COMPACTOR.get(), () -> 16.0);
			BlockStressValues.IMPACTS.register(BONE_CARVER.get(), () -> 8.0);
			// Yield Chamber: 128 SU per RPM = 16384 SU at its 128 RPM minimum. The amplifier has a base cost of 256 SU per RPM.
			BlockStressValues.IMPACTS.register(YIELD_CHAMBER.get(), () -> 128.0);
			BlockStressValues.IMPACTS.register(RESONANCE_AMPLIFIER.get(), () -> (double) ResonanceAmplifierBlockEntity.BASE_IMPACT);
		});
	}

	private void registerCapabilities(RegisterCapabilitiesEvent event) {
		event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, POLISHER_BE.get(), (be, side) -> be.capability);
		event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, SYNTHESIZER_BE.get(), (be, side) -> be.capability);
		event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, SYNTHESIZER_BE.get(), (be, side) -> be.tank);
		event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ORE_ROASTER_BE.get(), (be, side) -> be.capability);
		event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ORE_ROASTER_BE.get(), (be, side) -> be.tank);
		event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, DEEP_PRESS_BE.get(), (be, side) -> be.capability);
		event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, DEEP_PRESS_BE.get(), (be, side) -> be.tank);
		event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, DIAMOND_COMPACTOR_BE.get(), (be, side) -> be.capability);
		event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, DIAMOND_COMPACTOR_BE.get(), (be, side) -> be.tank);
		event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, BONE_CARVER_BE.get(), (be, side) -> be.capability);
		event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, YIELD_CHAMBER_BE.get(), (be, side) -> be.capability);
		event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, YIELD_CHAMBER_BE.get(), (be, side) -> be.tank);
		event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, RESONANCE_AMPLIFIER_BE.get(), (be, side) -> be.capability);
		event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, RESONANCE_AMPLIFIER_BE.get(), (be, side) -> be.tank);
		event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, INFUSER_BE.get(), (be, side) -> be.capability);
		event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, INFUSER_BE.get(), (be, side) -> be.tank);
	}

	public static ResourceLocation asResource(String path) {
		return ResourceLocation.fromNamespaceAndPath(ID, path);
	}
}
