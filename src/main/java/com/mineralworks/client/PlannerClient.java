package com.mineralworks.client;

import net.minecraft.client.Minecraft;

/** Client-only entry point, so the common item class never loads the screen on a server. */
public final class PlannerClient {
	private PlannerClient() {
	}

	public static void open() {
		Minecraft.getInstance().setScreen(new PlannerScreen());
	}
}
