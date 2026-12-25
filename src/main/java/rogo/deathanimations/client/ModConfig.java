package rogo.deathanimations.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import rogo.deathanimations.DeathAnimations;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Settings, saved in config/rogos-death-animations.json. */
public final class ModConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("rogos-death-animations.json");
	private static ModConfig instance;

	public static final int MIN_DURATION_TICKS = 5;   // 0.25 s
	public static final int MAX_DURATION_TICKS = 100; // 5 s
	public static final int DURATION_STEP_TICKS = 5;  // 0.25 s
	public static final int VANILLA_DURATION_TICKS = 20;

	/** The settings for one target (my kills, other players, ...). */
	public static final class TargetSettings {
		public DeathStyle style = DeathStyle.VANILLA;
		/** true = the body stops where it died, false = it keeps sliding with the knockback */
		public boolean stopInPlace = true;
		/** how long the body stays before it disappears */
		public int durationTicks = VANILLA_DURATION_TICKS;
		public ColorMode colorMode = ColorMode.AUTO;
		/** 0xRRGGBB, used when colorMode is CUSTOM */
		public int color = 0xA03CFF;
		/** percent: 0 to 300 */
		public int particleAmount = 100;
		/** percent: 25 to 300 */
		public int particleSpeed = 100;
		/** percent: 25 to 300. Particle size, how far they spread, how high Launch goes */
		public int effectSize = 100;
		/** percent: 0 to 200 */
		public int soundVolume = 100;
		/** DEFAULT = the style's own sounds, CUSTOM = customSound instead */
		public SoundMode soundMode = SoundMode.DEFAULT;
		public String customSound = SoundList.DEFAULT_CUSTOM;

		public TargetSettings() {
		}

		TargetSettings(DeathStyle style) {
			this.style = style;
		}

		public TargetSettings copy() {
			TargetSettings c = new TargetSettings(style);
			c.stopInPlace = stopInPlace;
			c.durationTicks = durationTicks;
			c.colorMode = colorMode;
			c.color = color;
			c.particleAmount = particleAmount;
			c.particleSpeed = particleSpeed;
			c.effectSize = effectSize;
			c.soundVolume = soundVolume;
			c.soundMode = soundMode;
			c.customSound = customSound;
			return c;
		}

		void fix() {
			if (style == null) style = DeathStyle.VANILLA;
			if (colorMode == null) colorMode = ColorMode.AUTO;
			if (soundMode == null) soundMode = SoundMode.DEFAULT;
			if (customSound == null || customSound.isBlank()) customSound = SoundList.DEFAULT_CUSTOM;
			durationTicks = clamp(durationTicks, MIN_DURATION_TICKS, MAX_DURATION_TICKS);
			particleAmount = clamp(particleAmount, 0, 300);
			particleSpeed = clamp(particleSpeed, 25, 300);
			effectSize = clamp(effectSize, 25, 300);
			soundVolume = clamp(soundVolume, 0, 200);
		}
	}

	public boolean enabled = true;
	/** percent, how zoomed in the settings preview is (and how close the in-world preview stands) */
	public int previewZoom = 100;
	/** sound ids you starred in the sound list */
	public List<String> favoriteSounds = new ArrayList<>();
	public Map<Target, TargetSettings> targets = defaults();

	public static TargetSettings defaultFor(Target target) {
		return new TargetSettings(target == Target.MY_KILLS ? DeathStyle.FADE : DeathStyle.VANILLA);
	}

	private static Map<Target, TargetSettings> defaults() {
		Map<Target, TargetSettings> map = new EnumMap<>(Target.class);
		for (Target target : Target.values()) map.put(target, defaultFor(target));
		return map;
	}

	private static int clamp(int value, int min, int max) {
		return Math.max(min, Math.min(max, value));
	}

	public TargetSettings settingsFor(Target target) {
		return targets.get(target);
	}

	public static ModConfig get() {
		if (instance == null) load();
		return instance;
	}

	public static void load() {
		instance = new ModConfig();
		if (Files.exists(FILE)) {
			try (Reader reader = Files.newBufferedReader(FILE)) {
				ModConfig loaded = GSON.fromJson(reader, ModConfig.class);
				if (loaded != null) instance = loaded;
			} catch (Exception e) {
				DeathAnimations.LOGGER.warn("Couldn't read the config, using defaults", e);
			}
		}
		// fill in anything missing or broken (new settings in an update, or a hand-edited file)
		Map<Target, TargetSettings> fixed = defaults();
		if (instance.targets != null) {
			instance.targets.forEach((target, settings) -> {
				if (target == null || settings == null) return;
				settings.fix();
				fixed.put(target, settings);
			});
		}
		instance.targets = fixed;
		instance.previewZoom = clamp(instance.previewZoom, 40, 250);
		if (instance.favoriteSounds == null) instance.favoriteSounds = new ArrayList<>();
	}

	public static void save() {
		try {
			Files.createDirectories(FILE.getParent());
			try (Writer writer = Files.newBufferedWriter(FILE)) {
				GSON.toJson(get(), writer);
			}
		} catch (IOException e) {
			DeathAnimations.LOGGER.warn("Couldn't save the config", e);
		}
	}
}
