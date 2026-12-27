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

	/** Settings written as text, to compare them (are these exactly a preset?) */
	public static String asJson(Object settings) {
		return GSON.toJson(settings);
	}
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("rogos-death-animations.json");
	private static ModConfig instance;

	/** While the settings are open: the Master volume there (even before Done), so previews follow it. */
	public static Integer previewMasterVolume = null;

	/** Master volume in percent (the settings screen's value while it's open). */
	public static int master() {
		return previewMasterVolume != null ? previewMasterVolume : get().masterVolume;
	}

	public static final int MIN_DURATION_TICKS = 5;   // 0.25 s
	public static final int MAX_DURATION_TICKS = 100; // 5 s
	public static final int DURATION_STEP_TICKS = 5;  // 0.25 s
	public static final int VANILLA_DURATION_TICKS = 20;

	/** Settings only for your own death: the camera and the death screen. */
	public static final class OwnDeathSettings {
		public CameraMode camera = CameraMode.FIRST_PERSON; // defaults = like the mod isn't there
		/** blocks */
		public int cameraDistance = 6;
		/** percent */
		public int cameraSpeed = 100;
		/** true = our death screen (buttons come after the animation), false = Minecraft's */
		public boolean customScreen = false;
		/** how long before the buttons show up (or before the auto respawn) */
		public int buttonDelayTicks = 40;
		/** with Minecraft's own death screen: when its buttons turn on (Minecraft's default is 1 second) */
		public int vanillaButtonDelayTicks = 20;
		/** respawn animation: how far it starts (blocks) and how fast (percent) */
		public int respawnDistance = 6;
		public int respawnSpeed = 100;
		/** auto respawn: fade to black before (ticks), fade back in after (ticks) */
		public int fadeOutTicks = 15;
		public int fadeInTicks = 12;
		/** Server default / On (fade to black and respawn by itself, never in hardcore) / Off */
		public AutoRespawnMode autoRespawnMode = AutoRespawnMode.SERVER_DEFAULT;
		/** how the camera comes back into your eyes after respawning */
		public RespawnAnimation respawnAnim = RespawnAnimation.OFF;
		/** screen effects while you're dead, percent (0 = off). Black & white and blur go in steps of 25. */
		public int grayPercent = 0;
		public int blurPercent = 0;
		public int redEdgePercent = 0;
		public int darkenPercent = 0;
		/** big text: "" = off */
		public String deathText = "";
		public TextAnimation textAnimation = TextAnimation.POP;
		/** 0xRRGGBB */
		public int textColor = 0xE02020;
		/** Custom = textColor, Rainbow = colours cycling, Auto = red */
		public ColorMode textColorMode = ColorMode.CUSTOM;
		/** percent */
		public int textSize = 100;
		/** ticks after death before the text shows */
		public int textDelayTicks = 10;
		public KillerInfo killerInfo = KillerInfo.NAME_AND_HEAD;

		public OwnDeathSettings copy() {
			OwnDeathSettings c = new OwnDeathSettings();
			c.camera = camera;
			c.cameraDistance = cameraDistance;
			c.cameraSpeed = cameraSpeed;
			c.customScreen = customScreen;
			c.buttonDelayTicks = buttonDelayTicks;
			c.vanillaButtonDelayTicks = vanillaButtonDelayTicks;
			c.respawnDistance = respawnDistance;
			c.respawnSpeed = respawnSpeed;
			c.fadeOutTicks = fadeOutTicks;
			c.fadeInTicks = fadeInTicks;
			c.autoRespawnMode = autoRespawnMode;
			c.respawnAnim = respawnAnim;
			c.grayPercent = grayPercent;
			c.blurPercent = blurPercent;
			c.redEdgePercent = redEdgePercent;
			c.darkenPercent = darkenPercent;
			c.deathText = deathText;
			c.textAnimation = textAnimation;
			c.textColor = textColor;
			c.textColorMode = textColorMode;
			c.textSize = textSize;
			c.textDelayTicks = textDelayTicks;
			c.killerInfo = killerInfo;
			return c;
		}

		void fix() {
			if (camera == null) camera = CameraMode.PULL_BACK;
			if (autoRespawnMode == null) autoRespawnMode = AutoRespawnMode.SERVER_DEFAULT;
			if (respawnAnim == null) respawnAnim = RespawnAnimation.FLY_DOWN;
			grayPercent = clamp(grayPercent / 25 * 25, 0, 100);
			blurPercent = clamp(blurPercent / 25 * 25, 0, 100);
			redEdgePercent = clamp(redEdgePercent, 0, 100);
			darkenPercent = clamp(darkenPercent, 0, 100);
			if (deathText == null) deathText = "";
			if (deathText.length() > 32) deathText = deathText.substring(0, 32);
			if (textAnimation == null) textAnimation = TextAnimation.POP;
			if (textColorMode == null) textColorMode = ColorMode.CUSTOM;
			textSize = clamp(textSize, 50, 300);
			textDelayTicks = clamp(textDelayTicks, 0, 60);
			if (killerInfo == null) killerInfo = KillerInfo.NAME_AND_HEAD;
			cameraDistance = clamp(cameraDistance, 2, 20);
			cameraSpeed = clamp(cameraSpeed, 25, 300);
			buttonDelayTicks = clamp(buttonDelayTicks, 0, 200);
			vanillaButtonDelayTicks = clamp(vanillaButtonDelayTicks, 0, 200);
			respawnDistance = clamp(respawnDistance, 2, 20);
			respawnSpeed = clamp(respawnSpeed, 25, 300);
			fadeOutTicks = clamp(fadeOutTicks, 2, 40);
			fadeInTicks = clamp(fadeInTicks, 2, 40);
		}
	}

	/** The settings for one target (my kills, other players, ...). */
	public static final class TargetSettings {
		public DeathStyle style = DeathStyle.VANILLA;
		/** true = the body stops where it died, false = it keeps sliding with the knockback */
		public boolean stopInPlace = false; // vanilla: the body keeps its speed (knockback, falling)
		/** how long the body stays before it disappears */
		public int durationTicks = VANILLA_DURATION_TICKS;
		public ColorMode colorMode = ColorMode.AUTO;
		/** 0xRRGGBB, used when colorMode is CUSTOM */
		public int color = 0xA03CFF;
		/** percent: 0 to 300 */
		public int particleAmount = 100;
		/** percent: 25 to 300 */
		public int particleSpeed = 100;
		/** percent: 25 to 300. Particle size and how far they spread */
		public int effectSize = 100;
		/** Launch: how high the body flies, in blocks (2 to 20) */
		public int launchHeight = 8;
		/** Launch: a spark trail in your colour follows the body up */
		public boolean launchTrail = true;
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
			c.launchHeight = launchHeight;
			c.launchTrail = launchTrail;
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
			if (launchHeight == 0) launchHeight = 8; // older config files
			launchHeight = clamp(launchHeight, 2, 20);
			soundVolume = clamp(soundVolume, 0, 200);
		}
	}

	public boolean enabled = true;
	/** percent, for every sound the mod plays */
	public int masterVolume = 100;
	public ShowIn showIn = ShowIn.BOTH;
	/** at most this many deaths get an effect at the same time (more get the vanilla death); 0 = no limit */
	public int effectLimit = 0;
	/** hover boxes on buttons (help); off for people who know the mod */
	public boolean hoverBoxes = false;
	/** percent, how zoomed in the settings preview is (and how close the in-world preview stands) */
	public int previewZoom = 100;
	/** Preview on stage: where the camera watches from, and how far (blocks) */
	public PreviewAngle previewAngle = PreviewAngle.FRONT;
	public int previewDistance = 5;
	/** degrees per second for the Circle angle */
	public int previewCircleSpeed = 40;
	public boolean previewHideCrosshair = true;
	public boolean previewHideChat = true;
	public PreviewTime previewTime = PreviewTime.WORLD;
	public PreviewWeather previewWeather = PreviewWeather.WORLD;
	/** High: smooth floor (about 3,400 tiles). Low: about 900 tiles, for slower computers. */
	public boolean previewStageHighQuality = true;
	/** true: stage sounds play like the box (same loudness anywhere); false: like in game (quieter further away) */
	public boolean previewFlatSound = true;
	public OwnDeathSettings ownDeath = new OwnDeathSettings();
	/** sound ids you starred in the sound list */
	public List<String> favoriteSounds = new ArrayList<>();
	public Map<Target, TargetSettings> targets = defaults();

	public static TargetSettings defaultFor(Target target) {
		return new TargetSettings(DeathStyle.VANILLA); // everything starts vanilla, like the mod isn't there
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
		instance.masterVolume = clamp(instance.masterVolume, 0, 200);
		if (instance.showIn == null) instance.showIn = ShowIn.BOTH;
		instance.effectLimit = clamp(instance.effectLimit, 0, 100);
		if (instance.previewAngle == null) instance.previewAngle = PreviewAngle.FRONT;
		instance.previewDistance = clamp(instance.previewDistance, 2, 12);
		instance.previewCircleSpeed = clamp(instance.previewCircleSpeed, 10, 120);
		if (instance.previewTime == null) instance.previewTime = PreviewTime.WORLD;
		if (instance.previewWeather == null) instance.previewWeather = PreviewWeather.WORLD;
		if (instance.favoriteSounds == null) instance.favoriteSounds = new ArrayList<>();
		if (instance.ownDeath == null) instance.ownDeath = new OwnDeathSettings();
		instance.ownDeath.fix();
	}

	/** True if the mod is on and allowed in this world (Singleplayer / Multiplayer setting). */
	public boolean activeHere() {
		if (!enabled) return false;
		if (showIn == ShowIn.BOTH) return true;
		boolean single = net.minecraft.client.Minecraft.getInstance().hasSingleplayerServer();
		return showIn == ShowIn.SINGLEPLAYER ? single : !single;
	}

	/** Reset everything: every setting back to how it was when the mod was installed. */
	public static void resetAll() {
		instance = new ModConfig();
		save();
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
