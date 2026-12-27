package rogo.deathanimations.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Your own death camera: starts when you die, and (if turned on) plays backwards into your eyes after you respawn.
 * Only moves your view, never through walls (fair play).
 */
public final class DeathCamera {
	/** how long the camera takes to reach its spot (at 100% speed) */
	private static final double MOVE_SECONDS = 2.5;
	/** how long the respawn animation takes (at 100% speed) */
	private static final double RESPAWN_SECONDS = 1.4;
	/** ticks to wait after respawning, so the server has moved you to your spawn point first */
	private static final int RESPAWN_WAIT_TICKS = 3;

	public record Pose(Vec3 position, float yaw, float pitch, boolean detached) {
	}

	private static boolean active = false;
	private static long startNanos;
	private static Vec3 eye;        // where your eyes were when you died
	private static Vec3 body;       // middle of your body (it falls over, so lower than standing)
	private static float yaw0, pitch0;
	private static int killerId = Integer.MIN_VALUE;
	private static String killerName = null;
	/** the death message's key, like "death.attack.lava": tells us the cause when nobody killed you */
	private static String deathKey = null;
	/** Minecraft makes a new player when you respawn, so this tells us the death is over */
	private static LocalPlayer deadPlayer;

	// look at killer: smoothed rotation
	private static float lookYaw, lookPitch;
	private static long lastFrameNanos;

	// respawn animation
	private static boolean respawning = false;
	private static int respawnWait = 0;
	private static long respawnStartNanos;
	private static RespawnAnimation respawnMode;
	private static float respawnAngle;

	// preview from the settings: uses the settings you haven't saved yet, and never stops by itself
	private static boolean preview = false;
	private static ModConfig.OwnDeathSettings previewSettings;

	private DeathCamera() {
	}

	private static ModConfig.OwnDeathSettings settings() {
		return previewSettings != null ? previewSettings : ModConfig.get().ownDeath;
	}

	/** Called when you die (the death screen opens). */
	public static void start(Component deathMessage) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null) return;
		preview = false;
		previewSettings = null;
		begin(player, player.getEyePosition(), player.position(), player.getYRot(), player.getXRot());
		killerId = findKiller(deathMessage, player);
	}

	/** Seconds since the death started (real or preview): the clock for the screen effects and text. */
	public static double secondsSinceStart() {
		return (System.nanoTime() - startNanos) / 1_000_000_000.0;
	}

	/** Name of whoever killed you (from the death message), or null. */
	public static String killerName() {
		return active ? killerName : null;
	}

	/** What killed you when nobody did ("Gravity", "Lava"...), or null for /kill and unknown causes. */
	public static String deathCause() {
		if (!active || deathKey == null) return null;
		String k = deathKey;
		if (k.startsWith("death.fell") || k.startsWith("death.attack.fall")) return "Gravity";
		String[][] causes = {
				{"death.attack.lava", "Lava"}, {"death.attack.hotFloor", "Magma"},
				{"death.attack.inFire", "Fire"}, {"death.attack.onFire", "Fire"}, {"death.attack.campfire", "Fire"},
				{"death.attack.drown", "Drowning"}, {"death.attack.outOfWorld", "the Void"},
				{"death.attack.starve", "Hunger"}, {"death.attack.cactus", "a Cactus"},
				{"death.attack.lightningBolt", "Lightning"}, {"death.attack.freeze", "Freezing"},
				{"death.attack.indirectMagic", "Magic"}, {"death.attack.magic", "Magic"},
				{"death.attack.wither", "the Wither effect"}, {"death.attack.explosion", "an Explosion"},
				{"death.attack.badRespawnPoint", "a Respawn Point"}, {"death.attack.flyIntoWall", "a Wall"},
				{"death.attack.inWall", "Suffocation"}, {"death.attack.cramming", "Cramming"},
				{"death.attack.sweetBerryBush", "a Berry Bush"}, {"death.attack.stalagmite", "a Stalagmite"},
				{"death.attack.fallingStalactite", "a Stalactite"}, {"death.attack.anvil", "an Anvil"},
				{"death.attack.fallingBlock", "a Falling Block"}, {"death.attack.dragonBreath", "Dragon Breath"},
				{"death.attack.dryout", "Drying Out"}, {"death.attack.sonic_boom", "a Sonic Boom"},
		};
		for (String[] cause : causes) if (k.startsWith(cause[0])) return cause[1];
		return null;
	}

	public static Entity killer() {
		return !active || Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.getEntity(killerId);
	}

	/** Preview in the world: the camera acts as if you died right where you stand. */
	public static void startPreview(ModConfig.OwnDeathSettings settings, Vec3 feet, float yaw, float pitch, double eyeHeight) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null) return;
		preview = true;
		previewSettings = settings;
		begin(player, feet.add(0, eyeHeight, 0), feet, yaw, pitch);
		killerId = Integer.MIN_VALUE;
	}

	/** End of the preview: play the respawn animation into your eyes (if it's turned on). */
	public static void endPreview() {
		if (!preview) return;
		boolean animation = settings().respawnAnim != RespawnAnimation.OFF;
		startRespawn(0);
		stop();
		preview = false;
		if (!animation) previewSettings = null;
	}

	/** Esc during a preview: stop everything at once. */
	public static void cancelPreview() {
		if (!preview && previewSettings == null) return;
		stop();
		respawning = false;
		preview = false;
		previewSettings = null;
	}

	private static void begin(LocalPlayer player, Vec3 eyePos, Vec3 feet, float yaw, float pitch) {
		active = true;
		respawning = false;
		deadPlayer = player;
		startNanos = System.nanoTime();
		lastFrameNanos = startNanos;
		eye = eyePos;
		body = feet.add(0, 0.4, 0);
		yaw0 = yaw;
		pitch0 = pitch;
		lookYaw = yaw0;
		lookPitch = pitch0;
	}

	/** Camera preview on the stage: how far the stage is from you, so the respawn animation flies into "your eyes" up there. */
	static Vec3 stageOffset = Vec3.ZERO;

	public static boolean isActive() {
		return active;
	}

	/** True while the death / respawn camera is moving your view (the mouse is ignored then). */
	public static boolean controlsView() {
		if (WorldPreview.locksMovement()) return true; // the whole camera preview: you just watch
		if (!ModConfig.get().activeHere()) return false;
		return respawning || (active && settings().camera != CameraMode.FIRST_PERSON);
	}

	/** True when the camera is (almost) inside the body's head: then the body isn't drawn. */
	private static boolean nearEye = true;

	public static boolean cameraNearEye() {
		return nearEye;
	}

	/** True while you're still dead from the death the camera started for. */
	public static boolean sameDeath() {
		return active && !preview && Minecraft.getInstance().player == deadPlayer;
	}

	private static void stop() {
		active = false;
		deadPlayer = null;
	}

	/**
	 * Every tick: notice when you've respawned. (The "you died" message can arrive a moment before
	 * your health hits 0, so being alive only counts after a few seconds.)
	 */
	public static void tick() {
		if (respawning && respawnWait > 0 && --respawnWait == 0) beginRespawnClock();
		if (!active || preview) return;
		LocalPlayer player = Minecraft.getInstance().player;
		double seconds = (System.nanoTime() - startNanos) / 1_000_000_000.0;
		boolean respawned = player != null && player != deadPlayer;
		if (player == null || respawned || (seconds > 3 && !player.isDeadOrDying())) {
			if (respawned) startRespawn(RESPAWN_WAIT_TICKS);
			stop();
		}
	}

	/** The respawn animation, after waiting a few ticks (the server moves you to your spawn point first). */
	private static void startRespawn(int waitTicks) {
		RespawnAnimation mode = settings().respawnAnim;
		if (mode == RespawnAnimation.OFF) return;
		respawning = true;
		respawnMode = mode;
		respawnWait = waitTicks;
		if (waitTicks == 0) beginRespawnClock();
	}

	private static void beginRespawnClock() {
		respawnStartNanos = System.nanoTime();
		LocalPlayer player = Minecraft.getInstance().player;
		respawnAngle = (player == null ? 0F : player.getYRot()) + 120F; // spirals 120 degrees, ends behind you
	}

	private static double secondsAtSpeed(long since) {
		return (System.nanoTime() - since) / 1_000_000_000.0 * settings().cameraSpeed / 100.0;
	}

	/** The camera for this frame, or null to leave it alone. */
	public static Pose pose(float partialTick) {
		Pose preview = WorldPreview.cameraPose(partialTick); // the in-world preview's own camera
		if (preview != null) return preview;
		Pose pose = computePose(partialTick);
		if (pose == null) {
			nearEye = true;
			return WorldPreview.stageEyePose(partialTick); // camera preview on the stage: your eyes are up there
		}
		// right at the start the camera is still in your head: stay first person so you don't see inside it
		Vec3 eyeNow = respawning && Minecraft.getInstance().player != null
				? Minecraft.getInstance().player.getEyePosition(partialTick).add(stageOffset) : eye;
		nearEye = eyeNow == null || pose.position().distanceTo(eyeNow) < 0.8;
		return nearEye && pose.detached() ? new Pose(pose.position(), pose.yaw(), pose.pitch(), false) : pose;
	}

	private static Pose computePose(float partialTick) {
		if (!ModConfig.get().activeHere()) return null;
		if (respawning) return respawnPose(partialTick);
		if (!active) return null;
		ModConfig.OwnDeathSettings s = settings();
		if (s.camera == CameraMode.FIRST_PERSON) return null;

		double seconds = secondsAtSpeed(startNanos);
		double e = ease(Math.min(1.0, seconds / MOVE_SECONDS));
		double distance = s.cameraDistance;
		// Launch: the body flies up, so the camera rises with it and keeps looking at it
		double lift = launchLift();
		Vec3 bodyTarget = body.add(0, lift, 0);

		switch (s.camera) {
			case PULL_BACK -> {
				// backwards and a bit up, looking at your body
				Vec3 back = forward(yaw0).scale(-distance * e).add(0, distance * 0.35 * e + lift * 0.7, 0);
				Vec3 pos = clip(eye, eye.add(back));
				return lookAt(pos, bodyTarget, true);
			}
			case FLY_UP -> {
				if (lift > 0 || launching()) {
					// with Launch, straight up would put the camera right in the body's way:
					// go up and back instead, and watch the body fly
					Vec3 up = forward(yaw0).scale(-distance * 0.8 * e).add(0, distance * 0.9 * e + lift * 0.8, 0);
					return lookAt(clip(eye, eye.add(up)), bodyTarget, true);
				}
				// straight up while tipping forward until you look down at your body
				Vec3 pos = clip(eye, eye.add(0, distance * 1.6 * e, 0));
				float pitch = (float) (pitch0 + (90.0 - pitch0) * e);
				return new Pose(pos, yaw0, pitch, true);
			}
			case CIRCLE -> {
				// slowly goes round your body
				float angle = yaw0 + (float) (seconds * 40.0);
				Vec3 pos = circlePos(body, angle, distance * e, distance * e).add(0, lift * 0.7, 0);
				return lookAt(pos, bodyTarget, true);
			}
			case LOOK_AT_KILLER -> {
				// stays in your eyes and smoothly turns towards whoever killed you
				Entity killer = Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.getEntity(killerId);
				long now = System.nanoTime();
				double dt = Math.min(0.1, (now - lastFrameNanos) / 1_000_000_000.0);
				lastFrameNanos = now;
				if (killer != null) {
					Pose target = lookAt(eye, killer.getEyePosition(partialTick), false);
					double follow = 1 - Math.exp(-dt * 5.0 * s.cameraSpeed / 100.0); // smooth, no jumps
					lookYaw += (float) (wrap(target.yaw() - lookYaw) * follow);
					lookPitch += (float) ((target.pitch() - lookPitch) * follow);
				}
				return new Pose(eye, lookYaw, lookPitch, false);
			}
			default -> {
				return null;
			}
		}
	}

	/** The death effect of this death (the previewed one on the stage). */
	private static ModConfig.TargetSettings effectSettings() {
		ModConfig.TargetSettings previewed = preview ? WorldPreview.previewEffectSettings() : null;
		return previewed != null ? previewed : ModConfig.get().settingsFor(Target.MY_DEATH);
	}

	private static boolean launching() {
		return effectSettings().style == DeathStyle.LAUNCH;
	}

	/** How high Launch has lifted your body by now (0 for other styles). Real time since the death, like the body. */
	private static double launchLift() {
		ModConfig.TargetSettings effect = effectSettings();
		if (effect.style != DeathStyle.LAUNCH) return 0;
		double ticks = (System.nanoTime() - startNanos) / 50_000_000.0;
		return EffectRecipe.launchOffset(effect, (float) Math.min(1.0, ticks / effect.durationTicks));
	}

	/** The death camera played backwards: from where it ended into your eyes at your spawn point. */
	private static Pose respawnPose(float partialTick) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null) {
			respawning = false;
			return null;
		}
		ModConfig.OwnDeathSettings s = settings();
		double t = respawnWait > 0 ? 0 : (System.nanoTime() - respawnStartNanos) / 1_000_000_000.0 * s.respawnSpeed / 100.0 / RESPAWN_SECONDS;
		if (t >= 1) {
			respawning = false;
			if (!preview) previewSettings = null;
			return null;
		}
		double out = 1 - ease(Math.min(1.0, t));    // 1 = far away, 0 = in your eyes
		double distance = s.respawnDistance;        // the respawn animation has its own distance and speed
		Vec3 eyeNow = player.getEyePosition(partialTick).add(stageOffset);
		Vec3 bodyNow = player.getPosition(partialTick).add(0, 0.9, 0).add(stageOffset);
		float yaw = player.getViewYRot(partialTick), pitch = player.getViewXRot(partialTick);

		Pose far = switch (respawnMode) {
			case FLY_DOWN -> new Pose(clip(eyeNow, eyeNow.add(0, distance * 1.6 * out, 0)), yaw, 90F, true);
			case SPIRAL_IN -> lookAt(circlePos(bodyNow, respawnAngle - (float) ((1 - out) * 120.0), distance * out, distance * out), bodyNow, true);
			default -> lookAt(clip(eyeNow, eyeNow.add(forward(yaw).scale(-distance * out).add(0, distance * 0.35 * out, 0))), bodyNow, true);
		};
		// turn from looking at your body to your own view as the camera arrives
		double blend = 1 - out;
		float finalYaw = far.yaw() + (float) (wrap(yaw - far.yaw()) * blend);
		float finalPitch = far.pitch() + (float) ((pitch - far.pitch()) * blend);
		return new Pose(far.position(), finalYaw, finalPitch, out > 0.08); // near the end: first person, no head in the way
	}

	// ------------------------------------------------------------ helpers

	private static Vec3 circlePos(Vec3 center, float angle, double radius, double height) {
		Vec3 pos = center.add(forward(angle).scale(-radius)).add(0, 1.0 + height * 0.4, 0);
		return clip(center.add(0, 1.0, 0), pos);
	}

	private static double ease(double x) {
		return 1 - Math.pow(1 - x, 3); // fast at first, gently slows down
	}

	private static Vec3 forward(float yaw) {
		double r = Math.toRadians(yaw);
		return new Vec3(-Math.sin(r), 0, Math.cos(r));
	}

	private static float wrap(float degrees) {
		float d = degrees % 360F;
		if (d >= 180F) d -= 360F;
		if (d < -180F) d += 360F;
		return d;
	}

	static Pose lookAt(Vec3 from, Vec3 to, boolean detached) {
		Vec3 d = to.subtract(from);
		double horizontal = Math.sqrt(d.x * d.x + d.z * d.z);
		float yaw = (float) (Math.toDegrees(Math.atan2(d.z, d.x)) - 90.0);
		float pitch = (float) -Math.toDegrees(Math.atan2(d.y, horizontal));
		return new Pose(from, yaw, pitch, detached);
	}

	/** Stops the camera in front of walls instead of going inside them. */
	static Vec3 clip(Vec3 from, Vec3 to) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || mc.player == null) return to;
		BlockHitResult hit = mc.level.clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
		if (hit.getType() == HitResult.Type.MISS) return to;
		Vec3 dir = to.subtract(from);
		double length = dir.length();
		if (length < 0.001) return from;
		return hit.getLocation().subtract(dir.scale(0.3 / length));
	}

	/** Best guess for who blew up the anchor: a player close to you who just swung their arm, else the closest one. */
	private static Entity guessAnchorUser(LocalPlayer you) {
		if (Minecraft.getInstance().level == null) return null;
		Entity swinging = null, closest = null;
		for (net.minecraft.world.entity.player.Player other : Minecraft.getInstance().level.players()) {
			if (other == you) continue;
			double d = other.distanceToSqr(you);
			if (d > 8 * 8) continue;
			if (isSwinging(other) && (swinging == null || d < swinging.distanceToSqr(you))) swinging = other;
			if (d <= 5 * 5 && (closest == null || d < closest.distanceToSqr(you))) closest = other;
		}
		return swinging != null ? swinging : closest;
	}

	private static boolean isSwinging(net.minecraft.world.entity.LivingEntity entity) {
		//? if >=26.1 {
		return entity.isSwinging();
		//?} else {
		/*return entity.swinging;
		*///?}
	}

	/** The death message says who killed you ("Rogo_2 was slain by Iron Golem"): find that entity nearby. */
	private static int findKiller(Component message, LocalPlayer player) {
		killerName = null;
		deathKey = null;
		if (message == null || !(message.getContents() instanceof TranslatableContents contents)) return Integer.MIN_VALUE;
		deathKey = contents.getKey();
		if (Minecraft.getInstance().level == null) return Integer.MIN_VALUE;
		Object[] args = contents.getArgs();
		// the 2nd part of "X was slain by Y" is the killer (falls, /kill... have no 2nd part)
		if (args.length > 1) killerName = args[1] instanceof Component c ? c.getString() : String.valueOf(args[1]);
		// a bed / respawn anchor blowing up in the wrong dimension: the 2nd part is a joke link, not a killer.
		// Minecraft never says who blew it up, so we guess: the player next to you who just clicked (swung).
		if (deathKey.startsWith("death.attack.badRespawnPoint")
				|| (deathKey.equals("death.attack.explosion") && args.length <= 1)) {
			killerName = null;
			Entity user = guessAnchorUser(player);
			if (user != null) {
				killerName = user.getName().getString();
				return user.getId();
			}
		}
		for (int i = 1; i < args.length; i++) {
			String name = args[i] instanceof Component c ? c.getString() : String.valueOf(args[i]);
			Entity best = null;
			for (Entity entity : Minecraft.getInstance().level.entitiesForRendering()) {
				if (entity == player || !entity.getName().getString().equals(name)) continue;
				if (best == null || entity.distanceToSqr(player) < best.distanceToSqr(player)) best = entity;
			}
			if (best != null) return best.getId();
		}
		return Integer.MIN_VALUE;
	}
}
