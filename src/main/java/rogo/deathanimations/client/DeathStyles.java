package rogo.deathanimations.client;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** Decides which settings a dying entity gets. */
public final class DeathStyles {
	private DeathStyles() {
	}

	public static boolean isDying(LivingEntity entity) {
		return entity.deathTime > 0 || entity.isDeadOrDying();
	}

	/** The settings for this entity's death, or null if it isn't dying (or the mod is off). */
	public static ModConfig.TargetSettings settingsFor(LivingEntity entity) {
		ModConfig.TargetSettings preview = WorldPreview.settingsFor(entity);
		if (preview != null) return isDying(entity) ? preview : null; // the in-world preview body
		ModConfig config = ModConfig.get();
		if (!config.activeHere() || !isDying(entity)) return null;
		Target target = targetOf(entity);
		// Effect limit: when too many deaths play at once, the extra ones get the normal vanilla death
		if (config.effectLimit > 0 && target != Target.MY_DEATH && !allowed(entity, config.effectLimit)) return null;
		return config.settingsFor(target);
	}

	/** which dying entities got an effect (true) or were over the limit (false); decided once per death */
	private static final java.util.Map<Integer, Boolean> decided = new java.util.HashMap<>();

	private static boolean allowed(LivingEntity entity, int limit) {
		Boolean known = decided.get(entity.getId());
		if (known != null) return known;
		// forget deaths that are over (the body is gone)
		var level = net.minecraft.client.Minecraft.getInstance().level;
		decided.keySet().removeIf(id -> {
			var e = level == null ? null : level.getEntity(id);
			return e == null || e.isRemoved();
		});
		long playing = decided.values().stream().filter(b -> b).count();
		boolean ok = playing < limit;
		decided.put(entity.getId(), ok);
		return ok;
	}

	public static DeathStyle styleFor(LivingEntity entity) {
		ModConfig.TargetSettings settings = settingsFor(entity);
		return settings == null ? DeathStyle.VANILLA : settings.style;
	}

	public static Target targetOf(LivingEntity entity) {
		if (entity instanceof Player player) {
			if (KillTracker.isMe(player)) return Target.MY_DEATH;
			return KillTracker.isMyKill(player) ? Target.MY_KILLS : Target.OTHER_PLAYERS;
		}
		return Target.MOBS;
	}
}
