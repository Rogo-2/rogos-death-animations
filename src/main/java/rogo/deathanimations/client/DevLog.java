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

	/** A button click sound: which widget played it (the first screen or widget class on the way there). */
	public static void click(net.minecraft.client.resources.sounds.SoundInstance sound) {
		if (!ON || sound == null) return;
		//? if >=1.21.11 {
		/*String id = sound.getResourceLocation().getPath();
		*///?} else {
		String id = sound.getLocation().getPath();
		//?}
		if (!id.equals("ui.button.click")) return;
		String from = "?";
		for (StackTraceElement e : Thread.currentThread().getStackTrace()) {
			String c = e.getClassName();
			if (c.contains("DevLog") || c.contains("SoundManager") || c.contains("Thread") || c.contains("SoundLog")) continue;
			if (c.startsWith("rogo.") || c.contains("gui")) {
				from = c.substring(c.lastIndexOf('.') + 1) + "." + e.getMethodName();
				break;
			}
		}
		DeathAnimations.LOGGER.info("[dev] click sound from {}", from);
	}
}
