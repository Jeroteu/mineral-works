package com.mineralworks.ponder;

import com.mineralworks.MineralWorksMod;

import net.createmod.ponder.api.level.PonderLevel;
import net.createmod.ponder.api.registration.IndexExclusionHelper;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.createmod.ponder.api.registration.SharedTextRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

/** Registers the Mineral Works scenes with Create's Ponder. Items and blocks listed together share one scene. */
public class MineralWorksPonder implements PonderPlugin {

	private static ResourceLocation id(String path) {
		return MineralWorksMod.asResource(path);
	}

	@Override
	public String getModId() {
		return MineralWorksMod.ID;
	}

	@Override
	public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
		helper.forComponents(id("rose_quartz_polisher"))
			.addStoryBoard("base", MineralWorksScenes::polisher);
		helper.forComponents(id("redstone_synthesizer"))
			.addStoryBoard("base", MineralWorksScenes::synthesizer);
		helper.forComponents(id("glowstone_infuser"))
			.addStoryBoard("base", MineralWorksScenes::infuser);
		helper.forComponents(id("ore_roaster"), id("raw_copper_nugget"), id("raw_zinc_nugget"))
			.addStoryBoard("base", MineralWorksScenes::roaster);
		helper.forComponents(id("deep_press"), id("bone_char"), id("netherite_scrap_nugget"), id("heat_catalyst"))
			.addStoryBoard("base", MineralWorksScenes::press);
		helper.forComponents(id("diamond_compactor"), id("diamond_scrap"), id("resonance_crystal"))
			.addStoryBoard("base", MineralWorksScenes::compactor);
		helper.forComponents(id("bone_carver"), id("synthetic_bone"))
			.addStoryBoard("base", MineralWorksScenes::carver);
		helper.forComponents(id("yield_chamber"), id("heat_catalyst"), id("coolant"))
			.addStoryBoard("base", MineralWorksScenes::yield_chamber);
		helper.forComponents(id("resonance_amplifier"), id("amplifier_coil"), id("resonance_crystal"), id("mineral_flux"))
			.addStoryBoard("base", MineralWorksScenes::amplifier);
	}

	public void registerTags(PonderTagRegistrationHelper<ResourceLocation> helper) {}

	public void registerSharedText(SharedTextRegistrationHelper helper) {}

	public void onPonderLevelRestore(PonderLevel ponderLevel) {}

	public void indexExclusions(IndexExclusionHelper helper) {}
}
