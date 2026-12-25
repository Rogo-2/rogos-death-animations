package rogo.deathanimations.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

import java.util.HashSet;
import java.util.Set;

/** Muting sounds: the game's death sound when the sound setting is Off, and the thunder of our own lightning. */
public final class DeathSounds {
	private DeathSounds() {
	}

	private static final Set<Integer> SILENT_BOLTS = new HashSet<>();

	public static void markSilentBolt(int id) {
		SILENT_BOLTS.add(id);
	}

	public static boolean isSilentBolt(int id) {
		return SILENT_BOLTS.contains(id);
	}

	/**
	 * True if this is the death sound of an entity right there whose sound setting is Off.
	 * (The server sends the death sound, sometimes before the client even knows the entity died,
	 * so this matches the sound's name with the entity type instead.)
	 */
	public static boolean shouldMute(ClientLevel level, double x, double y, double z, SoundEvent sound) {
		ModConfig config = ModConfig.get();
		if (!config.enabled) return false;
		String path = sound.location().getPath();
		if (!path.startsWith("entity.") || !path.endsWith(".death")) return false;
		AABB box = new AABB(x - 1.5, y - 1.5, z - 1.5, x + 1.5, y + 2.5, z + 1.5);
		for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, box)) {
			String type = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath();
			if (!path.equals("entity." + type + ".death")) continue;
			if (config.settingsFor(DeathStyles.targetOf(entity)).soundMode == SoundMode.OFF) return true;
		}
		return false;
	}
}
