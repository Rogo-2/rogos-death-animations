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
		if (!config.enabled || !isDying(entity)) return null;
		return config.settingsFor(targetOf(entity));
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
