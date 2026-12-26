package com.mineralworks.ponder;

import com.mineralworks.MineralWorksMod;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.simpleRelays.ShaftBlock;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.EntityElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * The Ponder scenes (the animated "how does this work" screens: hold W over an item, in the game or in JEI). Every scene
 * puts the machine on a shaft in front of the player and explains it step by step. The texts are in the lang file as
 * mineralworks.ponder.[scene].header / text_1, text_2, ... in the same order as below.
 */
public class MineralWorksScenes {

	private static ItemStack stack(String id) {
		return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
	}

	public static void polisher(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("rose_quartz_polisher", "Polishing Rose Quartz");
		scene.configureBasePlate(0, 0, 5);
		scene.world().showSection(util.select().layer(0), Direction.UP);

		BlockPos shaft = util.grid().at(2, 1, 2);
		BlockPos machine = util.grid().at(2, 2, 2);
		scene.world().setBlock(shaft, AllBlocks.SHAFT.getDefaultState().setValue(ShaftBlock.AXIS, Axis.Y), false);
		scene.world().setBlock(machine, MineralWorksMod.POLISHER.get().defaultBlockState(), false);
		scene.idle(5);
		scene.world().showSection(util.select().position(shaft), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().position(machine), Direction.DOWN);
		scene.idle(10);
		scene.world().setKineticSpeed(util.select().fromTo(shaft, machine), 64);
		scene.effects().rotationSpeedIndicator(shaft);
		scene.idle(15);

		scene.overlay().showText(94).attachKeyFrame()
			.text("The Rose Quartz Polisher is powered from below. It turns Rose Quartz into Polished Rose Quartz")
			.pointAt(util.vector().blockSurface(machine, Direction.UP))
			.placeNearTarget();
		scene.idle(104);
		scene.overlay().showText(62)
			.text("Feed it by hand, with belts or funnels, or throw items onto it")
			.pointAt(util.vector().blockSurface(machine, Direction.UP))
			.placeNearTarget();
		scene.idle(72);
		{
			ItemStack stack = stack("create:rose_quartz");
			Vec3 at = util.vector().topOf(machine).add(0, 1.2, 0);
			scene.overlay().showControls(at, Pointing.DOWN, 20).withItem(stack);
			scene.idle(8);
			ElementLink<EntityElement> dropped = scene.world().createItemEntity(at, util.vector().of(0, 0, 0), stack);
			scene.idle(30);
			scene.world().modifyEntity(dropped, Entity::discard);
			scene.idle(5);
		}
		scene.overlay().showText(89)
			.text("Nether Quartz plus Redstone Dust also makes Polished Rose Quartz, but takes twice as long")
			.pointAt(util.vector().blockSurface(machine, Direction.UP))
			.placeNearTarget();
		scene.idle(99);
		scene.overlay().showText(64).attachKeyFrame()
			.text("Take the result with an empty hand, or pull it out with a funnel")
			.pointAt(util.vector().blockSurface(machine, Direction.UP))
			.placeNearTarget();
		scene.idle(74);
	}

	public static void synthesizer(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("redstone_synthesizer", "Making Redstone");
		scene.configureBasePlate(0, 0, 5);
		scene.world().showSection(util.select().layer(0), Direction.UP);

		BlockPos shaft = util.grid().at(2, 1, 2);
		BlockPos machine = util.grid().at(2, 2, 2);
		scene.world().setBlock(shaft, AllBlocks.SHAFT.getDefaultState().setValue(ShaftBlock.AXIS, Axis.Y), false);
		scene.world().setBlock(machine, MineralWorksMod.SYNTHESIZER.get().defaultBlockState(), false);
		scene.idle(5);
		scene.world().showSection(util.select().position(shaft), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().position(machine), Direction.DOWN);
		scene.idle(10);
		scene.world().setKineticSpeed(util.select().fromTo(shaft, machine), 64);
		scene.effects().rotationSpeedIndicator(shaft);
		scene.idle(15);

		scene.overlay().showText(104).attachKeyFrame()
			.text("The Redstone Synthesizer turns Cobblestone and an Iron Nugget into Redstone Dust, using the heat of lava")
			.pointAt(util.vector().blockSurface(machine, Direction.UP))
			.placeNearTarget();
		scene.idle(114);
		{
			ItemStack stack = stack("minecraft:cobblestone");
			Vec3 at = util.vector().topOf(machine).add(0, 1.2, 0);
			scene.overlay().showControls(at, Pointing.DOWN, 20).withItem(stack);
			scene.idle(8);
			ElementLink<EntityElement> dropped = scene.world().createItemEntity(at, util.vector().of(0, 0, 0), stack);
			scene.idle(30);
			scene.world().modifyEntity(dropped, Entity::discard);
			scene.idle(5);
		}
		scene.overlay().showText(90)
			.text("Each cycle uses 1 Cobblestone, 1 Iron Nugget and 250 mB of lava, and makes 4 Redstone Dust")
			.pointAt(util.vector().blockSurface(machine, Direction.UP))
			.placeNearTarget();
		scene.idle(100);
		scene.overlay().showText(85)
			.text("Lava comes in through Create fluid pipes or from lava buckets. The tank holds 4000 mB")
			.pointAt(util.vector().blockSurface(machine, Direction.UP))
			.placeNearTarget();
		scene.idle(95);
		scene.overlay().showText(78).attachKeyFrame()
			.text("Glowstone Dust in the booster slot raises the output from 4 to 6 Redstone Dust")
			.pointAt(util.vector().blockSurface(machine, Direction.UP))
			.placeNearTarget();
		scene.idle(88);
	}

	public static void infuser(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("glowstone_infuser", "Making Glowstone Dust");
		scene.configureBasePlate(0, 0, 5);
		scene.world().showSection(util.select().layer(0), Direction.UP);

		BlockPos shaft = util.grid().at(2, 1, 2);
		BlockPos machine = util.grid().at(2, 2, 2);
		scene.world().setBlock(shaft, AllBlocks.SHAFT.getDefaultState().setValue(ShaftBlock.AXIS, Axis.Y), false);
		scene.world().setBlock(machine, MineralWorksMod.INFUSER.get().defaultBlockState(), false);
		scene.idle(5);
		scene.world().showSection(util.select().position(shaft), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().position(machine), Direction.DOWN);
		scene.idle(10);
		scene.world().setKineticSpeed(util.select().fromTo(shaft, machine), 64);
		scene.effects().rotationSpeedIndicator(shaft);
		scene.idle(15);

		scene.overlay().showText(68).attachKeyFrame()
			.text("The Glowstone Infuser makes the booster for the Redstone Synthesizer")
			.pointAt(util.vector().blockSurface(machine, Direction.UP))
			.placeNearTarget();
		scene.idle(78);
		{
			ItemStack stack = stack("minecraft:redstone");
			Vec3 at = util.vector().topOf(machine).add(0, 1.2, 0);
			scene.overlay().showControls(at, Pointing.DOWN, 20).withItem(stack);
			scene.idle(8);
			ElementLink<EntityElement> dropped = scene.world().createItemEntity(at, util.vector().of(0, 0, 0), stack);
			scene.idle(30);
			scene.world().modifyEntity(dropped, Entity::discard);
			scene.idle(5);
		}
		scene.overlay().showText(71)
			.text("1 Redstone Dust, 1 Gold Nugget and 125 mB of lava make 2 Glowstone Dust")
			.pointAt(util.vector().blockSurface(machine, Direction.UP))
			.placeNearTarget();
		scene.idle(81);
		scene.overlay().showText(62)
			.text("Lava comes in through pipes or buckets. The tank holds 4000 mB")
			.pointAt(util.vector().blockSurface(machine, Direction.UP))
			.placeNearTarget();
		scene.idle(72);
	}

	public static void roaster(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("ore_roaster", "Roasting Rock into Raw Nuggets");
		scene.configureBasePlate(0, 0, 5);
		scene.world().showSection(util.select().layer(0), Direction.UP);

		BlockPos shaft = util.grid().at(2, 1, 2);
		BlockPos machine = util.grid().at(2, 2, 2);
		scene.world().setBlock(shaft, AllBlocks.SHAFT.getDefaultState().setValue(ShaftBlock.AXIS, Axis.Y), false);
		scene.world().setBlock(machine, MineralWorksMod.ORE_ROASTER.get().defaultBlockState(), false);
		scene.idle(5);
		scene.world().showSection(util.select().position(shaft), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().position(machine), Direction.DOWN);
		scene.idle(10);
		scene.world().setKineticSpeed(util.select().fromTo(shaft, machine), 128);
		scene.effects().rotationSpeedIndicator(shaft);
		scene.idle(15);

		scene.overlay().showText(92).attachKeyFrame()
			.text("The Ore Roaster needs at least 128 RPM and 2048 SU. Slower than that and it stops and smokes")
			.pointAt(util.vector().blockSurface(machine, Direction.UP))
			.placeNearTarget();
		scene.idle(102);
		scene.overlay().showText(72)
			.text("Gravel and lava make Tuff. Cobblestone, Obsidian and lava make Deepslate")
			.pointAt(util.vector().blockSurface(machine, Direction.UP))
			.placeNearTarget();
		scene.idle(82);
		{
			ItemStack stack = stack("minecraft:gravel");
			Vec3 at = util.vector().topOf(machine).add(0, 1.2, 0);
			scene.overlay().showControls(at, Pointing.DOWN, 20).withItem(stack);
			scene.idle(8);
			ElementLink<EntityElement> dropped = scene.world().createItemEntity(at, util.vector().of(0, 0, 0), stack);
			scene.idle(30);
			scene.world().modifyEntity(dropped, Entity::discard);
			scene.idle(5);
		}
		scene.overlay().showText(63)
			.text("Tuff with Gunpowder and lava is roasted into Raw Copper Nuggets")
			.pointAt(util.vector().blockSurface(machine, Direction.UP))
			.placeNearTarget();
		scene.idle(73);
		scene.overlay().showText(61).attachKeyFrame()
			.text("Deepslate with Gunpowder and Bone Char gives Raw Zinc Nuggets")
			.pointAt(util.vector().blockSurface(machine, Direction.UP))
			.placeNearTarget();
		scene.idle(71);
		scene.overlay().showText(82)
			.text("Smelt the raw nuggets in a furnace or blast furnace to get copper and zinc nuggets")
			.pointAt(util.vector().blockSurface(machine, Direction.UP))
			.placeNearTarget();
		scene.idle(92);
		scene.overlay().showText(73)
			.text("Look at the machine with Engineer's Goggles to see what it is waiting for")
			.pointAt(util.vector().blockSurface(machine, Direction.UP))
			.placeNearTarget();
		scene.idle(83);
	}

	public static void press(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("deep_press", "Pressing Diamond Scrap");
		scene.configureBasePlate(0, 0, 5);
		scene.world().showSection(util.select().layer(0), Direction.UP);

		BlockPos shaft = util.grid().at(2, 1, 2);
		BlockPos machine = util.grid().at(2, 2, 2);
		scene.world().setBlock(shaft, AllBlocks.SHAFT.getDefaultState().setValue(ShaftBlock.AXIS, Axis.Y), false);
		scene.world().setBlock(machine, MineralWorksMod.DEEP_PRESS.get().defaultBlockState(), false);
		scene.idle(5);
		scene.world().showSection(util.select().position(shaft), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().position(machine), Direction.DOWN);
		scene.idle(10);
		scene.world().setKineticSpeed(util.select().fromTo(shaft, machine), 256);
		scene.effects().rotationSpeedIndicator(shaft);
		scene.idle(15);

		scene.overlay().showText(60).attachKeyFrame()
			.text("The Deep Press needs at least 256 RPM and 8192 SU")
			.pointAt(util.vector().blockSurface(machine, Direction.UP))
			.placeNearTarget();
		scene.idle(70);
		{
			ItemStack stack = stack("mineralworks:bone_char");
			Vec3 at = util.vector().topOf(machine).add(0, 1.2, 0);
			scene.overlay().showControls(at, Pointing.DOWN, 20).withItem(stack);
			scene.idle(8);
			ElementLink<EntityElement> dropped = scene.world().createItemEntity(at, util.vector().of(0, 0, 0), stack);
			scene.idle(30);
			scene.world().modifyEntity(dropped, Entity::discard);
			scene.idle(5);
		}
		scene.overlay().showText(83)
			.text("2 Bone Char and 1 Iron Nugget with 1000 mB of lava are pressed into 1 Diamond Scrap")
			.pointAt(util.vector().blockSurface(machine, Direction.UP))
			.placeNearTarget();
		scene.idle(93);
		scene.overlay().showText(100)
			.text("2 Crying Obsidian and 4 Soul Sand with lava have only a 5% chance of making a Netherite Scrap Nugget")
			.pointAt(util.vector().blockSurface(machine, Direction.UP))
			.placeNearTarget();
		scene.idle(110);
		scene.overlay().showText(78).attachKeyFrame()
			.text("Sometimes some of the Crying Obsidian or Soul Sand comes back into the machine")
			.pointAt(util.vector().blockSurface(machine, Direction.UP))
			.placeNearTarget();
		scene.idle(88);
		scene.overlay().showText(60)
			.text("9 Netherite Scrap Nuggets craft into 1 Netherite Scrap")
			.pointAt(util.vector().blockSurface(machine, Direction.UP))
			.placeNearTarget();
		scene.idle(70);
	}

	public static void compactor(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("diamond_compactor", "Fusing Diamond Scrap");
		scene.configureBasePlate(0, 0, 5);
		scene.world().showSection(util.select().layer(0), Direction.UP);

		BlockPos shaft = util.grid().at(2, 1, 2);
		BlockPos machine = util.grid().at(2, 2, 2);
		scene.world().setBlock(shaft, AllBlocks.SHAFT.getDefaultState().setValue(ShaftBlock.AXIS, Axis.Y), false);
		scene.world().setBlock(machine, MineralWorksMod.DIAMOND_COMPACTOR.get().defaultBlockState(), false);
		scene.idle(5);
		scene.world().showSection(util.select().position(shaft), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().position(machine), Direction.DOWN);
		scene.idle(10);
		scene.world().setKineticSpeed(util.select().fromTo(shaft, machine), 128);
		scene.effects().rotationSpeedIndicator(shaft);
		scene.idle(15);

		scene.overlay().showText(60).attachKeyFrame()
			.text("The Diamond Compactor needs at least 128 RPM")
			.pointAt(util.vector().blockSurface(machine, Direction.UP))
			.placeNearTarget();
		scene.idle(70);
		{
			ItemStack stack = stack("mineralworks:diamond_scrap");
			Vec3 at = util.vector().topOf(machine).add(0, 1.2, 0);
			scene.overlay().showControls(at, Pointing.DOWN, 20).withItem(stack);
			scene.idle(8);
			ElementLink<EntityElement> dropped = scene.world().createItemEntity(at, util.vector().of(0, 0, 0), stack);
			scene.idle(30);
			scene.world().modifyEntity(dropped, Entity::discard);
			scene.idle(5);
		}
		scene.overlay().showText(60)
			.text("8 Diamond Scrap and 500 mB of lava are fused into 1 Diamond")
			.pointAt(util.vector().blockSurface(machine, Direction.UP))
			.placeNearTarget();
		scene.idle(70);
		scene.overlay().showText(84)
			.text("It also makes Resonance Crystals from 16 Diamond Scrap and 2 Netherite Scrap Nuggets")
			.pointAt(util.vector().blockSurface(machine, Direction.UP))
			.placeNearTarget();
		scene.idle(94);
	}

	public static void carver(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("bone_carver", "Carving Synthetic Bone");
		scene.configureBasePlate(0, 0, 5);
		scene.world().showSection(util.select().layer(0), Direction.UP);

		BlockPos shaft = util.grid().at(2, 1, 2);
		BlockPos machine = util.grid().at(2, 2, 2);
		scene.world().setBlock(shaft, AllBlocks.SHAFT.getDefaultState().setValue(ShaftBlock.AXIS, Axis.Y), false);
		scene.world().setBlock(machine, MineralWorksMod.BONE_CARVER.get().defaultBlockState(), false);
		scene.idle(5);
		scene.world().showSection(util.select().position(shaft), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().position(machine), Direction.DOWN);
		scene.idle(10);
		scene.world().setKineticSpeed(util.select().fromTo(shaft, machine), 64);
		scene.effects().rotationSpeedIndicator(shaft);
		scene.idle(15);

		scene.overlay().showText(60).attachKeyFrame()
			.text("The Bone Carver needs only 64 RPM and no lava")
			.pointAt(util.vector().blockSurface(machine, Direction.UP))
			.placeNearTarget();
		scene.idle(70);
		{
			ItemStack stack = stack("minecraft:bone_block");
			Vec3 at = util.vector().topOf(machine).add(0, 1.2, 0);
			scene.overlay().showControls(at, Pointing.DOWN, 20).withItem(stack);
			scene.idle(8);
			ElementLink<EntityElement> dropped = scene.world().createItemEntity(at, util.vector().of(0, 0, 0), stack);
			scene.idle(30);
			scene.world().modifyEntity(dropped, Entity::discard);
			scene.idle(5);
		}
		scene.overlay().showText(60)
			.text("A Bone Block is carved into 2 Synthetic Bones")
			.pointAt(util.vector().blockSurface(machine, Direction.UP))
			.placeNearTarget();
		scene.idle(70);
		scene.overlay().showText(72)
			.text("A Synthetic Bone gives 1 Bone Meal or 1 Bone Char, less than a real bone")
			.pointAt(util.vector().blockSurface(machine, Direction.UP))
			.placeNearTarget();
		scene.idle(82);
		scene.overlay().showText(69).attachKeyFrame()
			.text("Bone Blocks are crafted from 9 Bone Meal, so this route needs no mobs")
			.pointAt(util.vector().blockSurface(machine, Direction.UP))
			.placeNearTarget();
		scene.idle(79);
	}

	public static void yield_chamber(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("yield_chamber", "Doubling a Machine's Output");
		scene.configureBasePlate(0, 0, 5);
		scene.world().showSection(util.select().layer(0), Direction.UP);

		BlockPos shaft = util.grid().at(2, 1, 2);
		BlockPos machine = util.grid().at(2, 2, 2);
		scene.world().setBlock(shaft, AllBlocks.SHAFT.getDefaultState().setValue(ShaftBlock.AXIS, Axis.Y), false);
		scene.world().setBlock(machine, MineralWorksMod.YIELD_CHAMBER.get().defaultBlockState(), false);
		scene.idle(5);
		scene.world().showSection(util.select().position(shaft), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().position(machine), Direction.DOWN);
		scene.idle(10);
		scene.world().setKineticSpeed(util.select().fromTo(shaft, machine), 128);
		scene.effects().rotationSpeedIndicator(shaft);
		scene.idle(15);

		BlockPos otherShaft = util.grid().at(1, 1, 2);
		BlockPos other = util.grid().at(1, 2, 2);
		scene.world().setBlock(otherShaft, AllBlocks.SHAFT.getDefaultState().setValue(ShaftBlock.AXIS, Axis.Y), false);
		scene.world().setBlock(other, MineralWorksMod.DEEP_PRESS.get().defaultBlockState(), false);
		scene.world().showSection(util.select().position(otherShaft), Direction.DOWN);
		scene.idle(4);
		scene.world().showSection(util.select().position(other), Direction.DOWN);
		scene.world().setKineticSpeed(util.select().fromTo(otherShaft, other), 128);
		scene.idle(15);
		scene.overlay().showText(68).attachKeyFrame()
			.text("The Yield Chamber is an endgame block. Place it touching any machine")
			.pointAt(util.vector().blockSurface(machine, Direction.WEST))
			.placeNearTarget();
		scene.idle(78);
		scene.overlay().showText(60)
			.text("It needs at least 128 RPM and costs 16384 SU of stress")
			.pointAt(util.vector().blockSurface(machine, Direction.UP))
			.placeNearTarget();
		scene.idle(70);
		scene.overlay().showText(72)
			.text("Each time the neighbouring machine finishes a job, its output is doubled")
			.pointAt(util.vector().blockSurface(machine, Direction.WEST))
			.placeNearTarget();
		scene.idle(82);
		scene.overlay().showText(114).attachKeyFrame()
			.text("Each boosted job uses 250 mB of lava, one charge of Heat Catalyst (24 jobs each) and one of Coolant (12 jobs each)")
			.pointAt(util.vector().blockSurface(machine, Direction.UP))
			.placeNearTarget();
		scene.idle(124);
		scene.overlay().showText(78)
			.text("If anything is missing, the machine just works normally and nothing is used up")
			.pointAt(util.vector().blockSurface(machine, Direction.UP))
			.placeNearTarget();
		scene.idle(88);
		scene.overlay().showText(86)
			.text("Netherite, Heat Catalyst, Resonance Crystal and Mineral Flux recipes are never doubled")
			.pointAt(util.vector().blockSurface(machine, Direction.UP))
			.placeNearTarget();
		scene.idle(96);
	}

	public static void amplifier(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("resonance_amplifier", "Amplifying a Network");
		scene.configureBasePlate(0, 0, 5);
		scene.world().showSection(util.select().layer(0), Direction.UP);

		BlockPos shaft = util.grid().at(2, 1, 2);
		BlockPos machine = util.grid().at(2, 2, 2);
		scene.world().setBlock(shaft, AllBlocks.SHAFT.getDefaultState().setValue(ShaftBlock.AXIS, Axis.Y), false);
		scene.world().setBlock(machine, MineralWorksMod.RESONANCE_AMPLIFIER.get().defaultBlockState(), false);
		scene.idle(5);
		scene.world().showSection(util.select().position(shaft), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().position(machine), Direction.DOWN);
		scene.idle(10);
		scene.world().setKineticSpeed(util.select().fromTo(shaft, machine), 32);
		scene.effects().rotationSpeedIndicator(shaft);
		scene.idle(15);

		scene.overlay().showText(99).attachKeyFrame()
			.text("The Resonance Amplifier multiplies the power your generators already make. It makes none on its own")
			.pointAt(util.vector().blockSurface(machine, Direction.UP))
			.placeNearTarget();
		scene.idle(109);
		scene.overlay().showText(60)
			.text("Connect it to a kinetic network with a shaft below it")
			.pointAt(util.vector().blockSurface(machine, Direction.SOUTH))
			.placeNearTarget();
		scene.idle(70);
		int[][] coilSpots = { {1, 2, 1}, {3, 2, 1}, {1, 2, 3}, {3, 2, 3}, {1, 3, 1}, {3, 3, 1}, {1, 3, 3}, {3, 3, 3} };
		for (int[] c : coilSpots) {
			BlockPos coil = util.grid().at(c[0], c[1], c[2]);
			scene.world().setBlock(coil, MineralWorksMod.AMPLIFIER_COIL.get().defaultBlockState(), false);
			scene.world().showSection(util.select().position(coil), Direction.DOWN);
			scene.idle(4);
		}
		scene.idle(10);
		scene.overlay().showText(88)
			.text("Amplifier Coils go anywhere in the 3x3x3 cube around it. 8 coils give a multiplier of x2")
			.pointAt(util.vector().blockSurface(machine, Direction.UP))
			.placeNearTarget();
		scene.idle(98);
		scene.overlay().showText(72).attachKeyFrame()
			.text("A network that makes 200,000 SU gets 400,000 SU while the amplifier runs")
			.pointAt(util.vector().blockSurface(machine, Direction.UP))
			.placeNearTarget();
		scene.idle(82);
		scene.overlay().showText(105)
			.text("It needs Resonance Crystals (20 minutes each), Mineral Flux (2 minutes each) and 20 mB of lava per second")
			.pointAt(util.vector().blockSurface(machine, Direction.UP))
			.placeNearTarget();
		scene.idle(115);
		scene.overlay().showText(101)
			.text("Without a running generator, or without upkeep, the bonus stops. Only one amplifier works per network")
			.pointAt(util.vector().blockSurface(machine, Direction.UP))
			.placeNearTarget();
		scene.idle(111);
	}
}
