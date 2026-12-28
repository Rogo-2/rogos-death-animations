package rogo.deathanimations.client;

import net.minecraft.world.phys.Vec3;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
//? if >=1.21.11 {
/*import net.minecraft.world.entity.monster.zombie.Zombie;
*///?} else {
import net.minecraft.world.entity.monster.Zombie;
//?}
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.phys.AABB;

import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * "In world" preview: closes the settings, puts a body a few blocks in front of you (only on your screen,
 * nobody else sees it), lets it die with the real effects, then opens the settings again.
 */
public final class WorldPreview {
	private static final int KILL_AT = 12;   // ticks standing before it dies
	private static final int AFTER = 30;     // ticks after the effect before the settings come back

	private static LivingEntity dummy;
	private static ModConfig.TargetSettings settings;
	private static Screen returnTo;
	private static int ticks;
	private static int endAt;
	private static boolean removing = false;
	private static int nextId = -2_000_000;
	/** camera preview: the body is you, standing where you are, and the death camera runs */
	private static boolean asYou = false;
	private static ModConfig.OwnDeathSettings cameraSettings;
	private static int respawnAt;
	/** every sound the preview can make, so stopping it early also silences it */
	private static final Set<ResourceLocation> sounds = new HashSet<>();

	private WorldPreview() {
	}

	/** The settings for the preview body, or null if this isn't it. */
	public static ModConfig.TargetSettings settingsFor(Entity entity) {
		return dummy != null && entity == dummy ? settings : null;
	}

	public static boolean isRemoving() {
		return removing;
	}

	/** On the stage with Sound "Like the box": sounds have no position (same loudness anywhere). */
	public static boolean flatSound() {
		return isActive() && ModConfig.get().previewFlatSound;
	}

	/** Flat sound only for the preview's own body: real deaths around you during a preview sound normal (by distance). */
	public static boolean flatSoundFor(Entity entity) {
		return flatSound() && entity != null && entity == dummy;
	}

	public static boolean isActive() {
		return dummy != null || returnTo != null;
	}

	/** During the camera preview your real player is hidden: the body standing in your place is drawn instead. */
	public static boolean hidesYou() {
		if (asYou) return dummy != null && ticks >= KILL_AT;
		return dummy != null && returnTo != null; // the preview camera might see you: you're hidden
	}

	private static float faceYou;
	private static long cameraStartNanos;

	/**
	 * The camera for the in-world preview (not the camera preview, that one uses the death camera):
	 * from the front, the side, above, or circling the body, at the distance you set.
	 */
	public static DeathCamera.Pose cameraPose(float partialTick) {
		if (asYou || dummy == null || returnTo == null) return null;
		ModConfig config = ModConfig.get();
		double distance = config.previewDistance;
		Vec3 body = dummy.getPosition(partialTick).add(0, 0.9, 0);
		double seconds = (System.nanoTime() - cameraStartNanos) / 1_000_000_000.0;

		Vec3 pos;
		switch (config.previewAngle) {
			case SIDE -> {
				// try both sides and use the one with more room; with walls on both sides, watch from the front
				Vec3 right = spot(body, faceYou + 90F, distance, false);
				Vec3 left = spot(body, faceYou - 90F, distance, false);
				pos = right.distanceTo(body) >= left.distanceTo(body) ? right : left;
				if (pos.distanceTo(body) < 1.6) pos = spot(body, faceYou, distance, false);
			}
			case ABOVE -> pos = spot(body, faceYou, distance, true);
			case CIRCLE -> pos = spot(body, faceYou + (float) (seconds * config.previewCircleSpeed), distance, false);
			default -> pos = spot(body, faceYou, distance, false);
		}

		// glide instead of jumping when a wall pushes the camera in or out (mostly while circling)
		long now = System.nanoTime();
		if (smoothPos == null) {
			smoothPos = pos;
		} else {
			double dt = Math.min(0.1, (now - lastFrameNanos) / 1_000_000_000.0);
			double k = 1.0 - Math.exp(-dt * 10.0);
			smoothPos = smoothPos.add(pos.subtract(smoothPos).scale(k));
		}
		lastFrameNanos = now;
		return DeathCamera.lookAt(smoothPos, body, true);
	}

	private static Vec3 smoothPos;
	private static long lastFrameNanos;

	/** Where the camera would be at this angle, stopped in front of walls. */
	private static Vec3 spot(Vec3 body, float angle, double distance, boolean above) {
		double r = Math.toRadians(angle);
		Vec3 forward = new Vec3(-Math.sin(r), 0, Math.cos(r));
		Vec3 want = above
				? body.add(forward.scale(distance * 0.35)).add(0, distance, 0)        // high up, looking down
				: body.add(forward.scale(distance)).add(0, 0.6 + distance * 0.15, 0); // around head height
		return DeathCamera.clip(body, want);
	}

	/** Camera preview on the stage: before the death and after the respawn you look out of "your eyes" up there. */
	public static DeathCamera.Pose stageEyePose(float partialTick) {
		Minecraft mc = Minecraft.getInstance();
		if (!asYou || returnTo == null || !PreviewStage.active() || mc.player == null) return null;
		Vec3 eye = PreviewStage.origin().add(0, mc.player.getEyeHeight(), 0);
		return new DeathCamera.Pose(eye, mc.player.getViewYRot(partialTick), mc.player.getViewXRot(partialTick), false);
	}

	/** The time of day the sky shows: the one you picked while a preview plays, otherwise the real one. */
	public static long previewTime(long real) {
		// back to the real time 2 ticks before the end, so the world behind the settings has it again
		if (returnTo == null || ticks >= endAt - 2) return real;
		PreviewTime time = ModConfig.get().previewTime;
		if (time == null || time.ticks < 0) return real;
		return Math.floorDiv(real, 24000L) * 24000L + time.ticks; // same day (and moon), other time
	}

	/** The weather while a preview plays (the one you picked), otherwise the real one. */
	public static float previewRain(float real) {
		if (returnTo == null || ticks >= endAt - 2) return real;
		PreviewWeather w = ModConfig.get().previewWeather;
		return w == null || w.rain < 0 ? real : w.rain;
	}

	public static float previewThunder(float real) {
		if (returnTo == null || ticks >= endAt - 2) return real;
		PreviewWeather w = ModConfig.get().previewWeather;
		return w == null || w.thunder < 0 ? real : w.thunder;
	}

	/** "Press Esc to exit" shows during every stage preview. */
	public static boolean showsEscHint() {
		return returnTo != null && !escaping && ticks < endAt - 4;
	}

	/** True while a preview is playing and the chat should be hidden. */
	public static boolean hidesChat() {
		return locksMovement() && ModConfig.get().previewHideChat;
	}

	/** True while a preview is playing and the crosshair should be hidden. */
	public static boolean hidesCrosshair() {
		return locksMovement() && ModConfig.get().previewHideCrosshair;
	}

	/** The camera preview, from the death until the "respawn" (screen effects show then). */
	/** the camera preview respawns by itself (auto respawn On, or Server default on a server with instant respawn) */
	private static boolean previewAuto = false;

	public static boolean previewAutoRespawn() {
		return previewAuto;
	}

	/** The stage's stand-in body (its death sound already has the right volume). */
	public static boolean isPreviewBody(net.minecraft.world.entity.Entity entity) {
		return entity != null && entity == dummy;
	}

	public static int ticksSinceDeath() {
		return ticks - KILL_AT;
	}

	public static int ticksUntilRespawn() {
		return respawnAt - ticks;
	}

	/** set by the settings before starting: this preview is the Effect step of My own death (shows a note) */
	public static boolean ownEffectNote = false;

	public static boolean showsEffectNote() {
		return ownEffectNote && !asYou && returnTo != null && !escaping;
	}

	public static boolean inPreviewDeath() {
		return asYou && returnTo != null && ticks >= KILL_AT && ticks < respawnAt;
	}

	/** When the pretend Cinematic death screen shows its buttons (your time, but not before the effect is done). */
	public static int cinematicButtonTicks() {
		return cameraSettings == null || settings == null ? 40 : OwnDeath.cinematicDelayTicks(cameraSettings, settings);
	}

	/** The death effect being previewed (null when no preview runs). */
	public static ModConfig.TargetSettings previewEffectSettings() {
		return settings;
	}

	public static ModConfig.OwnDeathSettings previewCameraSettings() {
		return cameraSettings;
	}

	/** Any in-world preview, from start to end: no walking and no looking around. */
	public static boolean locksMovement() {
		return returnTo != null; // every in-world preview: you just watch (no walking, no looking around)
	}

	/** The stand-in body isn't drawn before it dies, or while the camera is still inside its head. */
	public static boolean hidesDummy(Entity entity) {
		return asYou && entity == dummy && (ticks < KILL_AT || DeathCamera.cameraNearEye());
	}

	/** Preview of your own death: the death effect plus the death camera and respawn animation, from your eyes. */
	public static void startAsYou(ModConfig.TargetSettings deathEffect, ModConfig.OwnDeathSettings camera, Screen settingsScreen) {
		start(deathEffect, false, settingsScreen);
		Minecraft mc = Minecraft.getInstance();
		if (dummy == null || mc.player == null) return;
		LocalPlayer player = mc.player;
		asYou = true;
		cameraSettings = camera.copy();
		Vec3 feet = PreviewStage.active() ? PreviewStage.origin() : player.position();
		DeathCamera.stageOffset = feet.subtract(player.position());
		//? if >=1.21.5 {
		/*dummy.snapTo(feet.x, feet.y, feet.z, player.getYRot(), player.getXRot());
		*///?} else {
		dummy.moveTo(feet.x, feet.y, feet.z, player.getYRot(), player.getXRot());
		//?}
		dummy.setYHeadRot(player.getYHeadRot());
		dummy.yBodyRot = player.yBodyRot;
		dummy.yBodyRotO = player.yBodyRot;
		// with buttons: they come at your time, stay a moment, then Respawn gets "clicked"
		// Server default: ask the server's rule right now (instant respawn or not), like a real death would
		if (mc.player != null) mc.player.shouldShowDeathScreen();
		previewAuto = cameraSettings.customScreen && (cameraSettings.autoRespawnMode == AutoRespawnMode.ON
				|| (cameraSettings.autoRespawnMode == AutoRespawnMode.SERVER_DEFAULT && OwnDeath.serverWantsInstantRespawn()));
		boolean buttons = !previewAuto;
		// Cinematic: never respawns (or shows buttons) before the death effect is done, like a real death
		int cinematic = OwnDeath.cinematicDelayTicks(cameraSettings, deathEffect);
		int buttonTime = cameraSettings.customScreen ? cinematic : cameraSettings.vanillaButtonDelayTicks;
		int deathTicks = buttons ? Math.max(40, buttonTime + PreviewDeathScreen.SHOW_TICKS) : Math.max(60, cinematic);
		respawnAt = KILL_AT + deathTicks;
		// after the "respawn": time for the respawn animation (shorter when it's off or fast)
		double animTicks = cameraSettings.respawnAnim == RespawnAnimation.OFF ? 0 : 28 * 100.0 / cameraSettings.respawnSpeed;
		endAt = respawnAt + 8 + (int) Math.ceil(animTicks);
	}

	public static void start(ModConfig.TargetSettings previewSettings, boolean zombie, Screen settingsScreen) {
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		LocalPlayer player = mc.player;
		if (level == null || player == null) return;
		cleanUp(); // never mix in anything left from a preview you stopped early

		// a spot in front of you, standing on the ground
		double distance = 4.0; // the body stands here; the preview camera then watches it from your settings
		float yaw = player.getYRot();
		double x = player.getX() - Math.sin(Math.toRadians(yaw)) * distance;
		double z = player.getZ() + Math.cos(Math.toRadians(yaw)) * distance;
		double y = findGround(level, x, player.getY(), z);
		{
			// on the stage high above you: nothing in the way, same view everywhere
			Vec3 stage = PreviewStage.build(level, player);
			x = stage.x;
			y = stage.y;
			z = stage.z;
		}

		LivingEntity body;
		if (zombie) {
			body = new Zombie(level);
		} else {
			PlayerSkin skin = player.getSkin();
			body = new RemotePlayer(level, new GameProfile(UUID.randomUUID(), player.getName().getString())) {
				{
					getEntityData().set(DATA_PLAYER_MODE_CUSTOMISATION, (byte) 0x7F); // show hat, jacket, sleeves...
				}

				@Override
				public PlayerSkin getSkin() {
					return skin; // your own skin
				}
			};
		}
		body.setId(nextId--);
		faceYou = yaw + 180F;
		cameraStartNanos = System.nanoTime();
		smoothPos = null;
		//? if >=1.21.5 {
		/*body.snapTo(x, y, z, faceYou, 0F);
		*///?} else {
		body.moveTo(x, y, z, faceYou, 0F);
		//?}
		body.setYHeadRot(faceYou);
		body.yBodyRot = faceYou;
		body.yBodyRotO = faceYou;
		level.addEntity(body);

		dummy = body;
		settings = previewSettings.copy();
		sounds.clear();
		for (EffectRecipe.Sound sound : EffectRecipe.start(settings).sounds()) sounds.add(sound.event().location());
		for (EffectRecipe.Sound sound : EffectRecipe.end(settings).sounds()) sounds.add(sound.event().location());
		sounds.add(SoundEvents.LIGHTNING_BOLT_THUNDER.location());
		sounds.add(SoundEvents.LIGHTNING_BOLT_IMPACT.location());
		sounds.add(SoundEvents.PLAYER_DEATH.location());
		sounds.add(SoundEvents.ZOMBIE_DEATH.location());
		returnTo = settingsScreen;
		ticks = 0;
		escaping = false;
		ScreenFade.holdBlack(); // starts black and fades in once the stage is drawn: no flash
		int effectTicks = settings.style.hidesBody ? 20 : settings.durationTicks;
		endAt = KILL_AT + effectTicks + AFTER + EffectRecipe.slowParticleExtra(settings); // slow particles get time to land
		Screens.open(null);
	}

	/** Every tick. */
	/** Esc was pressed: the preview keeps playing while it fades out, like the normal end. */
	private static boolean escaping = false;

	/**
	 * Called before any screen opens. During a preview, Esc's pause menu (or anything else) doesn't open at all:
	 * the preview fades out like its normal end instead, and the settings come back.
	 */
	public static boolean blocksScreen(Screen screen) {
		if (screen == null || returnTo == null || screen == returnTo || ticks <= 2) return false;
		startEscape();
		return true;
	}

	private static void startEscape() {
		if (escaping) return;
		escaping = true;
		endAt = Math.min(endAt, ticks + 10); // black after 5 ticks, real time at 8, settings at 10
		ScreenFade.fadeOut(5);
	}

	public static void tick() {
		if (dummy == null && returnTo == null) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || (dummy != null && dummy.level() != mc.level)) {
			dummy = null;
			returnTo = null;
			PreviewStage.remove();
			DeathCamera.stageOffset = Vec3.ZERO;
			return;
		}
		ticks++;
		if (ticks == 2) ScreenFade.fadeIn(6);
		if (ticks == endAt - 9) ScreenFade.fadeOut(5); // fade out at the end; fully black before the time switches back

		if (asYou && ticks == KILL_AT) {
			DeathCamera.startPreview(cameraSettings, dummy.position(), dummy.getYRot(), dummy.getXRot(), dummy.getEyeHeight());
		}
		if (asYou && ticks == respawnAt && !escaping
				&& !previewAuto) {
			PreviewPanel.playUi(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(), 0.25F, 1F); // the Respawn "click"
		}
		if (asYou && ticks == respawnAt) {
			// "respawn": the body goes, the camera comes back into your eyes
			if (previewAuto && !escaping) ScreenFade.fadeIn(cameraSettings.fadeInTicks);
			removeDummy();
			DeathCamera.endPreview();
		}
		if (asYou && !escaping && previewAuto && ticks == respawnAt - cameraSettings.fadeOutTicks) {
			ScreenFade.fadeOut(cameraSettings.fadeOutTicks);
		}

		if (ticks == KILL_AT && dummy != null) {
			dummy.hurtTime = 10;   // red flash, like a real hit
			dummy.setHealth(0F);   // starts dying: the mod's normal death code takes over from here
			if (!DeathSounds.replacesVanillaSound(settings)) { // Minecraft's death sound, only when that's the sound you picked
				boolean zombie = dummy instanceof Zombie;
				float volume = settings.soundVolume / 100F * ModConfig.master() / 100F; // tab volume x master
				if (volume > 0F && flatSound()) DeathSounds.playUi(zombie ? SoundEvents.ZOMBIE_DEATH : SoundEvents.PLAYER_DEATH, volume, 1F); // like the box
				else if (volume > 0F) mc.level.playLocalSound(dummy.getX(), dummy.getY(), dummy.getZ(),
						zombie ? SoundEvents.ZOMBIE_DEATH : SoundEvents.PLAYER_DEATH,
						zombie ? SoundSource.HOSTILE : SoundSource.PLAYERS, volume, 1F, false);
			}
		}

		// fallback: if something still got a screen open, close it and fade out
		if (ticks > 2 && Screens.current() != null) {
			Screens.open(null);
			startEscape();
		}

		// done: back to the settings
		if (ticks >= endAt) {
			if (escaping) {
				DeathCamera.cancelPreview();
				escaping = false;
			}
			asYou = false;
			cleanUp();
			ScreenFade.clear();
			Screen back = returnTo;
			returnTo = null;
			if (back != null) Screens.open(back);
		}
	}

	/** Removes the body, the particles and the mod's lightning, so the next preview starts clean. */
	private static void cleanUp() {
		Minecraft mc = Minecraft.getInstance();
		removeDummy();
		PreviewStage.remove();
		DeathCamera.stageOffset = Vec3.ZERO;
		asYou = false;
		for (ResourceLocation sound : sounds) mc.getSoundManager().stop(sound, null);
		sounds.clear();
		if (mc.level == null) return;
		((rogo.deathanimations.mixin.ParticleEngineInvoker) mc.particleEngine).rda$clearParticles();
		List<Integer> bolts = new ArrayList<>();
		for (Entity entity : mc.level.entitiesForRendering()) {
			if (entity instanceof LightningBolt && DeathEffects.isOurBolt(entity.getId())) bolts.add(entity.getId());
		}
		for (int id : bolts) mc.level.removeEntity(id, Entity.RemovalReason.DISCARDED);
	}

	private static void removeDummy() {
		Minecraft mc = Minecraft.getInstance();
		if (dummy != null && mc.level != null) {
			removing = true;
			try {
				mc.level.removeEntity(dummy.getId(), Entity.RemovalReason.DISCARDED);
			} finally {
				removing = false;
			}
		}
		dummy = null;
	}

	/** The first free spot with solid ground under it, near the given height. */
	private static double findGround(ClientLevel level, double x, double startY, double z) {
		int top = (int) Math.floor(startY) + 3;
		for (int y = top; y > top - 10; y--) {
			BlockPos below = BlockPos.containing(x, y - 1, z);
			boolean solidBelow = !level.getBlockState(below).getCollisionShape(level, below).isEmpty();
			boolean free = level.noCollision(new AABB(x - 0.3, y, z - 0.3, x + 0.3, y + 1.8, z + 0.3));
			if (solidBelow && free) return y;
		}
		return startY;
	}
}
