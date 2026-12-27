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

	/** our lightning bolts and how loud their thunder is (0 = silent) */
	private static final java.util.Map<Integer, Float> BOLT_VOLUME = new java.util.HashMap<>();

	public static void setBoltVolume(int id, float factor) {
		BOLT_VOLUME.put(id, factor);
	}

	/** 1 for normal lightning, our setting for the mod's bolts. */
	public static float boltVolume(int id) {
		return BOLT_VOLUME.getOrDefault(id, 1F);
	}

	/** true for lightning that the mod made (the Lightning style), not real lightning. */
	public static boolean isOurBolt(int id) {
		return BOLT_VOLUME.containsKey(id);
	}

	/** Thunder for the Lightning style: its own sound, so it follows Style's sound and the Volume (x Master). */
	public static float thunderVolume(ModConfig.TargetSettings s) {
		if (s.soundMode != SoundMode.DEFAULT) return 0F;
		return s.soundVolume / 100F * ModConfig.master() / 100F;
	}

	/**
	 * True if this is the death sound of an entity right there whose sound setting is Off.
	 * (The server sends the death sound, sometimes before the client even knows the entity died,
	 * so this matches the sound's name with the entity type instead.)
	 */
	/**
	 * True if Minecraft's own death sound should NOT play: you only hear one sound, the one you picked.
	 * Vanilla = Minecraft's sound. Default = the style's sound (Minecraft's if the style has none). Custom = yours. Off = none.
	 */
	public static boolean replacesVanillaSound(ModConfig.TargetSettings s) {
		return switch (s.soundMode) {
			case VANILLA -> false;
			case DEFAULT -> s.style.hasSound;
			case CUSTOM, OFF -> true;
		};
	}

	public static boolean shouldMute(ClientLevel level, double x, double y, double z, SoundEvent sound) {
		ModConfig.TargetSettings s = settingsForDeathSound(level, x, y, z, sound);
		return s != null && replacesVanillaSound(s);
	}

	/**
	 * When Minecraft's own death sound does play: how loud, from the tab's Volume and the Master volume
	 * (1 = unchanged). -1 if this isn't a death sound we look after.
	 */
	public static float vanillaVolume(ClientLevel level, double x, double y, double z, SoundEvent sound) {
		ModConfig.TargetSettings s = settingsForDeathSound(level, x, y, z, sound);
		if (s == null || replacesVanillaSound(s)) return -1F;
		return s.soundVolume / 100F * ModConfig.master() / 100F;
	}

	/**
	 * The settings of the entity this death sound belongs to, or null.
	 * (The server sends the death sound, sometimes before the client even knows the entity died,
	 * so this matches the sound's name with the entity type instead.)
	 */
	private static ModConfig.TargetSettings settingsForDeathSound(ClientLevel level, double x, double y, double z, SoundEvent sound) {
		ModConfig config = ModConfig.get();
		if (!config.activeHere()) return null;
		String path = sound.location().getPath();
		if (!path.startsWith("entity.") || !path.endsWith(".death")) return null;
		AABB box = new AABB(x - 1.5, y - 1.5, z - 1.5, x + 1.5, y + 2.5, z + 1.5);
		for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, box)) {
			if (WorldPreview.isPreviewBody(entity)) continue; // the preview plays its own sound at the right volume
			String type = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath();
			if (path.equals("entity." + type + ".death")) return config.settingsFor(DeathStyles.targetOf(entity));
		}
		return null;
	}

	/** How loud our lightning's thunder is at 100% (the same in the box, on the stage and in game). */
	public static final float THUNDER_LOUDNESS = 0.6F;

	/**
	 * Plays a sound with no position (same loudness wherever the camera is). Used on the stage so it
	 * sounds like the box preview. Over 100%: the same sound a few times at once.
	 */
	public static void playUi(SoundEvent sound, float volume, float pitch) {
		float[] loud = EffectRecipe.loudness(volume);
		for (int i = 0; i < (int) loud[1]; i++) {
			net.minecraft.client.Minecraft.getInstance().getSoundManager().play(PreviewPanel.uiSound(sound, loud[0], pitch));
		}
	}
}
