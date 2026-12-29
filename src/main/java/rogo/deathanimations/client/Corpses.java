package rogo.deathanimations.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/**
 * Controls how long a dead body stays.
 * The server removes bodies after 1 second. For longer durations we keep the body on screen
 * (it can't be hit and never blocks your hits); for shorter ones we hide it early.
 */
public final class Corpses {
	/** bodies the server already removed, but we keep showing */
	private static final Set<Integer> kept = new HashSet<>();
	/** bodies whose time is up: hidden, poof already played */
	private static final Set<Integer> finished = new HashSet<>();
	/** deaths whose start effect (explosion, lightning, ...) already played */
	private static final Set<Integer> started = new HashSet<>();
	/** true while we remove a body ourselves or play its poof, so our own hooks let it through */
	private static boolean bypass = false;

	private Corpses() {
	}

	public static boolean isBypassing() {
		return bypass;
	}

	public static boolean isKept(Entity entity) {
		return kept.contains(entity.getId());
	}

	/** True once the body's time is up (it gets hidden). */
	public static boolean isFinished(LivingEntity entity) {
		if (finished.contains(entity.getId())) return true;
		ModConfig.TargetSettings settings = DeathStyles.settingsFor(entity);
		return settings != null && entity.deathTime >= settings.durationTicks;
	}

	/**
	 * Called when the server removes an entity. Returns true if we keep it a bit longer instead.
	 */
	public static boolean shouldKeep(Entity entity) {
		if (bypass || WorldPreview.isRemoving() || !(entity instanceof LivingEntity living)) return false;
		if (living == Minecraft.getInstance().player) return false;
		ModConfig.TargetSettings settings = DeathStyles.settingsFor(living);
		if (settings == null || settings.style.hidesBody) return false;
		if (isFinished(living)) return false;
		kept.add(living.getId());
		return true;
	}

	/** A dying body drawn away from where it really is (frozen in place, or launched into the sky). */
	public static boolean drawnElsewhere(Entity entity) {
		if (!(entity instanceof LivingEntity living) || !DeathStyles.isDying(living) || isFinished(living)) return false;
		return FrozenPoses.positionOf(living) != null || DeathStyles.styleFor(living) == DeathStyle.LAUNCH;
	}

	/** Every tick: end bodies whose time is up. */
	public static void tick() {
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		if (level == null) {
			kept.clear();
			finished.clear();
			started.clear();
			return;
		}

		for (Entity entity : level.entitiesForRendering()) {
			if (!(entity instanceof LivingEntity living) || !DeathStyles.isDying(living)) continue;
			ModConfig.TargetSettings settings = DeathStyles.settingsFor(living);
			if (settings == null) continue;

			if (started.add(living.getId())) DeathEffects.onDeathStart(living, settings);

			if (settings.style.hidesBody) continue;
			if (settings.style == DeathStyle.LAUNCH && living.deathTime < settings.durationTicks && !finished.contains(living.getId())) {
				DeathEffects.trail(living, settings); // sparks follow the body up (if Trail is on)
			}
			if (living.deathTime < settings.durationTicks || finished.contains(living.getId())) continue;

			finished.add(living.getId());
			Vec3 frozenAt = settings.stopInPlace ? FrozenPoses.positionOf(living) : null;
			if (settings.style.poofAtEnd) poof(living, frozenAt);
			DeathEffects.onDeathEnd(living, settings, frozenAt != null ? frozenAt : living.position());
		}

		// remove the bodies we were keeping once their time is up
		for (Integer id : Set.copyOf(kept)) {
			Entity entity = level.getEntity(id);
			if (entity == null) {
				kept.remove(id);
			} else if (finished.contains(id)) {
				kept.remove(id);
				bypass = true;
				try {
					level.removeEntity(id, Entity.RemovalReason.DISCARDED);
				} finally {
					bypass = false;
				}
			}
		}
		// forget a finished body once it's gone, or alive again: you respawn as the same entity (same id),
		// so without this every death after your first was "already finished" and your body hid instantly
		finished.removeIf(id -> !(level.getEntity(id) instanceof LivingEntity living) || !DeathStyles.isDying(living));
		started.removeIf(id -> !(level.getEntity(id) instanceof LivingEntity living) || !DeathStyles.isDying(living));
	}

	/**
	 * Plays the poof cloud. With "Stop in place" the real entity has kept sliding, so for a moment
	 * we move it to where the frozen body is drawn, so the poof appears there.
	 */
	private static void poof(LivingEntity entity, Vec3 frozenAt) {
		Vec3 realPos = entity.position();
		bypass = true;
		try {
			if (frozenAt != null) entity.setPos(frozenAt.x, frozenAt.y, frozenAt.z);
			entity.makePoofParticles();
		} finally {
			if (frozenAt != null) entity.setPos(realPos.x, realPos.y, realPos.z);
			bypass = false;
		}
	}
}
