package rogo.deathanimations.client;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** The sounds you can pick in the settings. */
public final class SoundList {
	private SoundList() {
	}

	public static final String DEFAULT_CUSTOM = "minecraft:entity.experience_orb.pickup";

	/** Hand-picked sounds that work well as kill / death sounds. Missing ones are skipped. */
	private static final String[] SUGGESTED = {
			"entity.experience_orb.pickup", "entity.player.levelup", "block.note_block.pling", "block.note_block.bell",
			"block.note_block.chime", "block.note_block.bit", "block.bell.use", "block.amethyst_block.break",
			"block.amethyst_cluster.break", "block.amethyst_block.resonate", "entity.firework_rocket.blast",
			"entity.firework_rocket.large_blast", "entity.firework_rocket.twinkle", "entity.generic.explode",
			"entity.lightning_bolt.thunder", "entity.lightning_bolt.impact", "item.trident.thunder",
			"block.anvil.land", "block.beacon.activate", "block.beacon.deactivate", "block.beacon.power_select",
			"block.respawn_anchor.deplete", "block.end_portal.spawn", "block.end_portal_frame.fill",
			"entity.wither.spawn", "entity.wither.death", "entity.ender_dragon.growl", "entity.ender_dragon.death",
			"entity.elder_guardian.curse", "entity.warden.sonic_boom", "entity.allay.death", "entity.blaze.death",
			"entity.player.attack.crit", "entity.player.attack.strong", "entity.arrow.hit_player",
			"ui.toast.challenge_complete", "entity.zombie_villager.cure", "entity.evoker.prepare_attack",
			"entity.illusioner.cast_spell", "block.conduit.activate", "block.glass.break", "entity.item.break",
			"block.chest.close", "entity.cat.ambient", "entity.villager.no", "entity.goat.screaming.ambient"
	};

	/** A to Z by the name shown in the list ("Amethyst block break", "Anvil land", ...) */
	public static final Comparator<String> BY_NAME = Comparator.comparing((String id) -> pretty(id).toLowerCase(Locale.ROOT));

	/** Sounds that come with the mod (Kenney.nl, CC0). */
	private static final String[] EXTRA = {
			"confirm_1", "confirm_2", "confirm_3", "confirm_4", "power_up_1", "power_up_2", "power_up_3", "power_up_4",
			"zap_up", "zap_down", "zap_two_tone", "zap", "phaser_up", "phaser_down", "three_tone", "two_tone",
			"low_three_tone", "laser_retro", "laser_big", "laser_small", "explosion_crunch", "explosion_long",
			"explosion_deep", "force_field", "metal_hit_1", "metal_hit_2", "glass_tap", "bong", "whoosh_up", "space_junk"
	};
	private static List<String> extra;

	public static List<String> extra() {
		if (extra == null) {
			List<String> list = new ArrayList<>();
			for (String name : EXTRA) list.add("rogos-death-animations:extra." + name);
			list.sort(BY_NAME);
			extra = list;
		}
		return extra;
	}

	private static List<String> all;
	private static List<String> suggested;

	/** Every sound Minecraft has (except music, which is minutes long). */
	public static List<String> all() {
		if (all == null) {
			List<String> list = new ArrayList<>();
			for (ResourceLocation id : BuiltInRegistries.SOUND_EVENT.keySet()) {
				String path = id.getPath();
				if (path.startsWith("music.") || path.startsWith("music_disc.")) continue;
				list.add(id.toString());
			}
			list.sort(BY_NAME);
			all = list;
		}
		return all;
	}

	public static List<String> suggested() {
		if (suggested == null) {
			List<String> list = new ArrayList<>();
			for (String path : SUGGESTED) {
				String id = "minecraft:" + path;
				if (all().contains(id)) list.add(id);
			}
			list.sort(BY_NAME);
			suggested = list;
		}
		return suggested;
	}

	/** "minecraft:block.note_block.bell" -> "Note block bell" (the block / entity / item part is left out) */
	public static String pretty(String id) {
		ResourceLocation parsed = ResourceLocation.tryParse(id);
		String path = parsed == null ? id : parsed.getPath();
		String[] parts = path.split("\\.");
		StringBuilder text = new StringBuilder();
		for (int i = parts.length > 1 ? 1 : 0; i < parts.length; i++) {
			if (!text.isEmpty()) text.append(' ');
			text.append(parts[i].replace('_', ' '));
		}
		String result = text.isEmpty() ? path : Character.toUpperCase(text.charAt(0)) + text.substring(1);
		if (parsed != null && !parsed.getNamespace().equals("minecraft") && !parsed.getNamespace().equals("rogos-death-animations")) {
			result = parsed.getNamespace() + ": " + result;
		}
		return result;
	}

	public static boolean matches(String id, String search) {
		if (search.isBlank()) return true;
		String s = search.toLowerCase(Locale.ROOT).trim();
		return id.toLowerCase(Locale.ROOT).contains(s) || pretty(id).toLowerCase(Locale.ROOT).contains(s);
	}

	public static SoundEvent event(String id) {
		ResourceLocation parsed = ResourceLocation.tryParse(id);
		if (parsed == null) parsed = ResourceLocation.parse(DEFAULT_CUSTOM);
		return SoundEvent.createVariableRangeEvent(parsed);
	}
}
