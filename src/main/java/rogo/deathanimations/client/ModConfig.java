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
import java.util.EnumMap;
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

		public TargetSettings() {
		}

		TargetSettings(DeathStyle style) {
			this.style = style;
		}

		public TargetSettings copy() {
			TargetSettings copy = new TargetSettings(style);
			copy.stopInPlace = stopInPlace;
			copy.durationTicks = durationTicks;
			return copy;
		}
	}

	public boolean enabled = true;
	/** colour of the particles for Explode, Crystal Shatter and Launch */
	public EffectColor effectColor = EffectColor.AUTO;
	public Map<Target, TargetSettings> targets = defaults();

	private static Map<Target, TargetSettings> defaults() {
		Map<Target, TargetSettings> map = new EnumMap<>(Target.class);
		map.put(Target.MY_KILLS, new TargetSettings(DeathStyle.FADE));
		map.put(Target.OTHER_PLAYERS, new TargetSettings(DeathStyle.VANILLA));
		map.put(Target.MY_DEATH, new TargetSettings(DeathStyle.VANILLA));
		map.put(Target.MOBS, new TargetSettings(DeathStyle.VANILLA));
		return map;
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
		// fill in anything missing or broken (new targets in an update, or a hand-edited file)
		Map<Target, TargetSettings> fixed = defaults();
		if (instance.targets != null) {
			instance.targets.forEach((target, settings) -> {
				if (target == null || settings == null) return;
				if (settings.style == null) settings.style = DeathStyle.VANILLA;
				settings.durationTicks = Math.max(MIN_DURATION_TICKS, Math.min(MAX_DURATION_TICKS, settings.durationTicks));
				fixed.put(target, settings);
			});
		}
		instance.targets = fixed;
		if (instance.effectColor == null) instance.effectColor = EffectColor.AUTO;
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
