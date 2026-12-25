package rogo.deathanimations.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Guesses which deaths are YOUR kills. The client isn't told who killed whom, so we remember:
 * - players you hit in the last 10 seconds
 * - crystals you broke and respawn anchors you set off in the last 2 seconds, near the player who died
 */
public final class KillTracker {
	private static final long HIT_MEMORY_TICKS = 200;       // 10 seconds
	private static final long EXPLOSION_MEMORY_TICKS = 40;  // 2 seconds
	private static final double EXPLOSION_RANGE = 12.0;

	private record Explosion(Vec3 pos, long time) {
	}

	/** entity id -> game time you last hit them */
	private static final Map<Integer, Long> lastHits = new HashMap<>();
	private static final Deque<Explosion> explosions = new ArrayDeque<>();
	/** entity id -> decided when their death started, so the answer doesn't change mid-animation */
	private static final Map<Integer, Boolean> decided = new HashMap<>();

	private KillTracker() {
	}

	private static long now() {
		Minecraft mc = Minecraft.getInstance();
		return mc.level == null ? 0 : mc.level.getGameTime();
	}

	/** Called when you attack an entity. */
	public static void onAttack(Entity target) {
		if (target instanceof EndCrystal) {
			explosions.addLast(new Explosion(target.position(), now()));
		} else if (target instanceof LivingEntity) {
			lastHits.put(target.getId(), now());
		}
	}

	/** Called when you set off a respawn anchor. */
	public static void onAnchorUsed(BlockPos pos) {
		explosions.addLast(new Explosion(Vec3.atCenterOf(pos), now()));
	}

	public static boolean isMyKill(LivingEntity dying) {
		return decided.computeIfAbsent(dying.getId(), id -> decide(dying));
	}

	private static boolean decide(LivingEntity dying) {
		long now = now();
		Long hit = lastHits.get(dying.getId());
		if (hit != null && now - hit <= HIT_MEMORY_TICKS) return true;
		for (Explosion explosion : explosions) {
			if (now - explosion.time() <= EXPLOSION_MEMORY_TICKS
					&& explosion.pos().distanceTo(dying.position()) <= EXPLOSION_RANGE) {
				return true;
			}
		}
		return false;
	}

	/** Every tick: forget old hits, and decisions for entities that are gone or alive again. */
	public static void tick() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) {
			lastHits.clear();
			explosions.clear();
			decided.clear();
			return;
		}
		long now = mc.level.getGameTime();
		lastHits.values().removeIf(time -> now - time > HIT_MEMORY_TICKS);
		while (!explosions.isEmpty() && now - explosions.peekFirst().time() > EXPLOSION_MEMORY_TICKS) {
			explosions.removeFirst();
		}
		Iterator<Map.Entry<Integer, Boolean>> it = decided.entrySet().iterator();
		while (it.hasNext()) {
			Entity entity = mc.level.getEntity(it.next().getKey());
			if (!(entity instanceof LivingEntity living) || !DeathStyles.isDying(living)) it.remove();
		}
	}

	/** True if this player is the one playing. */
	public static boolean isMe(Player player) {
		return player == Minecraft.getInstance().player;
	}
}
