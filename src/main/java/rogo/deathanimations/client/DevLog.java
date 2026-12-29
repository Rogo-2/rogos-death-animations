package rogo.deathanimations.client;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.sounds.SoundEvent;
import rogo.deathanimations.DeathAnimations;

/**
 * Test-client only (never in the released mod): writes the death effects and sounds the mod plays to the log,
 * so a strange sound can be traced back to what played it.
 */
public final class DevLog {
	private static final boolean ON = FabricLoader.getInstance().isDevelopmentEnvironment();

	private DevLog() {
	}

	public static void effect(String where, String what) {
		if (ON) DeathAnimations.LOGGER.info("[dev] {}: {}", where, what);
	}

	public static void sound(String where, SoundEvent sound, float volume) {
		if (ON) DeathAnimations.LOGGER.info("[dev] {} sound: {} ({}%)", where, sound.location(), Math.round(volume * 100));
	}

	/** A widget played its click sound: which one, its label, and on what (mouseClicked = press, onRelease = letting go). */
	public static void click(net.minecraft.client.gui.components.AbstractWidget widget) {
		if (!ON) return;
		String why = "?";
		boolean next = false;
		for (StackTraceElement e : Thread.currentThread().getStackTrace()) {
			if (next && !e.getMethodName().equals("playDownSound")) {
				why = e.getClassName().substring(e.getClassName().lastIndexOf('.') + 1) + "." + e.getMethodName();
				break;
			}
			if (e.getMethodName().equals("playDownSound")) next = true;
		}
		DeathAnimations.LOGGER.info("[dev] click sound: {} \"{}\" via {}", widget.getClass().getSimpleName(),
				widget.getMessage().getString(), why);
	}
}
