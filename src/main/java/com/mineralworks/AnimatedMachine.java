package com.mineralworks;

import net.minecraft.world.item.ItemStack;

/** What the client renderers need to know to animate a machine. Implemented by every machine block entity. */
public interface AnimatedMachine {

	/** The stack to show lying on the spinning wheel (input while there is one, else the output). */
	ItemStack displayItem();

	/** Lava level from 0 to 1, or -1 for machines without a lava tank. */
	float lavaFraction();

	/** Progress of the current job from 0 to 1, or -1 when idle. */
	default float progress(float partialTicks) {
		return -1;
	}
}
