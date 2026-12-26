package com.mineralworks;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;

/** Tiny helper for the soft working sounds of the machines (vanilla sounds, no audio files). */
public class MachineSounds {

	/**
	 * Plays {@code sound} every {@code interval} ticks while a machine works. The pitch rises with the rotation speed.
	 * Call this on the client only.
	 */
	public static void working(Level level, BlockPos pos, SoundEvent sound, float speed, int interval, float volume) {
		if (level.getGameTime() % interval != 0)
			return;
		float pitch = 0.7f + Math.min(1f, Math.abs(speed) / 256f) * 0.6f;
		level.playLocalSound(pos, sound, SoundSource.BLOCKS, volume, pitch, false);
	}
}
