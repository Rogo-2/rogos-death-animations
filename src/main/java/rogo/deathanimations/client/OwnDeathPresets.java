package rogo.deathanimations.client;

import java.util.List;

/**
 * One-click looks for your own death. A preset sets the death effect, camera, screen effects and text.
 * It leaves your choices about the death screen and auto respawn alone.
 */
public final class OwnDeathPresets {
	private OwnDeathPresets() {
	}

	public interface Apply {
		void apply(ModConfig.TargetSettings effect, ModConfig.OwnDeathSettings o);
	}

	public record Preset(String name, String description, Apply apply) {
	}

	public static final List<Preset> ALL = List.of(
			new Preset("Default", "The mod's own default look", (e, o) -> {
				ModConfig.TargetSettings d = ModConfig.defaultFor(Target.MY_DEATH);
				e.style = d.style;
				e.stopInPlace = d.stopInPlace;
				e.durationTicks = d.durationTicks;
				e.colorMode = d.colorMode;
				e.color = d.color;
				e.particleAmount = d.particleAmount;
				e.particleSpeed = d.particleSpeed;
				e.effectSize = d.effectSize;
				e.soundVolume = d.soundVolume;
				e.soundMode = d.soundMode;
				e.customSound = d.customSound;
				ModConfig.OwnDeathSettings f = new ModConfig.OwnDeathSettings();
				camera(o, f.camera, f.cameraDistance, f.cameraSpeed, f.respawnAnim);
				screen(o, f.grayPercent, f.blurPercent, f.redEdgePercent, f.darkenPercent);
				o.deathText = f.deathText;
				o.textAnimation = f.textAnimation;
				o.textColor = f.textColor;
				o.textColorMode = f.textColorMode;
				o.textSize = f.textSize;
				o.textDelayTicks = f.textDelayTicks;
				o.killerInfo = f.killerInfo;
			}),
			new Preset("Clean", "Vanilla fall, camera pulls back, nothing else", (e, o) -> {
				effect(e, DeathStyle.VANILLA, 30);
				camera(o, CameraMode.PULL_BACK, 5, 100, RespawnAnimation.ZOOM_IN);
				screen(o, 0, 0, 0, 0);
				text(o, "", TextAnimation.FADE, 0xFFFFFF, 100, 10, KillerInfo.NAME_AND_HEAD);
			}),
			new Preset("Crime game", "Grey world, slow pull back, big red text", (e, o) -> {
				effect(e, DeathStyle.VANILLA, 60);
				camera(o, CameraMode.PULL_BACK, 7, 50, RespawnAnimation.FLY_DOWN);
				screen(o, 100, 0, 0, 25);
				text(o, "ELIMINATED", TextAnimation.FADE, 0xE02020, 180, 15, KillerInfo.NAME);
			}),
			new Preset("Movie", "Camera circles you, soft blur, darker", (e, o) -> {
				effect(e, DeathStyle.VANILLA, 60);
				camera(o, CameraMode.CIRCLE, 6, 60, RespawnAnimation.SPIRAL_IN);
				screen(o, 50, 25, 0, 45);
				text(o, "", TextAnimation.FADE, 0xFFFFFF, 100, 10, KillerInfo.NAME_AND_HEAD);
			}),
			new Preset("Arcade", "Rainbow explosion, fly up, GAME OVER", (e, o) -> {
				effect(e, DeathStyle.EXPLODE, 30);
				e.colorMode = ColorMode.RAINBOW;
				e.particleAmount = 150;
				camera(o, CameraMode.FLY_UP, 8, 150, RespawnAnimation.FLY_DOWN);
				screen(o, 0, 0, 0, 0);
				text(o, "GAME OVER", TextAnimation.POP, 0xFFB020, 220, 5, KillerInfo.NAME_AND_HEAD);
			}),
			new Preset("Dramatic", "Lightning, high camera, R.I.P. slams in", (e, o) -> {
				effect(e, DeathStyle.LIGHTNING, 60);
				camera(o, CameraMode.FLY_UP, 10, 70, RespawnAnimation.FLY_DOWN);
				screen(o, 75, 0, 60, 30);
				text(o, "R.I.P.", TextAnimation.SLAM, 0xFFFFFF, 200, 10, KillerInfo.NAME_AND_HEAD);
			}),
			new Preset("Crystal PvP", "Crystal shatter, look at your killer, GG", (e, o) -> {
				effect(e, DeathStyle.CRYSTAL_SHATTER, 20);
				e.colorMode = ColorMode.CUSTOM;
				e.color = 0xA03CFF;
				camera(o, CameraMode.LOOK_AT_KILLER, 6, 150, RespawnAnimation.OFF);
				screen(o, 0, 0, 40, 0);
				text(o, "GG", TextAnimation.POP, 0xA03CFF, 200, 0, KillerInfo.NAME_AND_HEAD);
			})
	);

	/** The preset your settings exactly match right now, or null = Custom. */
	public static Preset matching(ModConfig.TargetSettings effect, ModConfig.OwnDeathSettings own) {
		String effectNow = ModConfig.asJson(effect), ownNow = ModConfig.asJson(own);
		for (Preset preset : ALL) {
			ModConfig.TargetSettings e = effect.copy();
			ModConfig.OwnDeathSettings o = own.copy();
			preset.apply().apply(e, o);
			if (ModConfig.asJson(e).equals(effectNow) && ModConfig.asJson(o).equals(ownNow)) return preset;
		}
		return null;
	}

	private static void effect(ModConfig.TargetSettings e, DeathStyle style, int durationTicks) {
		ModConfig.TargetSettings fresh = ModConfig.defaultFor(Target.MY_DEATH);
		e.style = style;
		e.durationTicks = durationTicks;
		e.stopInPlace = true;
		e.colorMode = fresh.colorMode;
		e.color = fresh.color;
		e.particleAmount = fresh.particleAmount;
		e.particleSpeed = fresh.particleSpeed;
		e.effectSize = fresh.effectSize;
		e.soundMode = SoundMode.DEFAULT;
	}

	private static void camera(ModConfig.OwnDeathSettings o, CameraMode mode, int distance, int speed, RespawnAnimation respawn) {
		o.camera = mode;
		o.cameraDistance = distance;
		o.cameraSpeed = speed;
		o.respawnAnim = respawn;
	}

	private static void screen(ModConfig.OwnDeathSettings o, int gray, int blur, int redEdge, int darken) {
		o.grayPercent = gray;
		o.blurPercent = blur;
		o.redEdgePercent = redEdge;
		o.darkenPercent = darken;
	}

	private static void text(ModConfig.OwnDeathSettings o, String text, TextAnimation animation, int color, int size,
							 int delayTicks, KillerInfo killer) {
		o.deathText = text;
		o.textAnimation = animation;
		o.textColor = color;
		o.textColorMode = ColorMode.CUSTOM;
		o.textSize = size;
		o.textDelayTicks = delayTicks;
		o.killerInfo = killer;
	}
}
