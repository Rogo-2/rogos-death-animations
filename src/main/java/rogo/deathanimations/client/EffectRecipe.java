package rogo.deathanimations.client;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.List;

/**
 * What each style spawns: bursts of particles and sounds.
 * The same recipe is played in the world and in the settings preview, so the preview matches the real thing.
 */
public final class EffectRecipe {
	/** DUST = particles in the chosen colour, SPARK = a lighter shade of the chosen colour */
	public enum Kind {DUST, SPARK, CRIT, END_ROD, PORTAL, TOTEM, FIREWORK, EXPLOSION, POOF}

	/** A burst of particles flying out in every direction. Speed in blocks per tick, size 1 = normal. */
	public record Burst(Kind kind, int count, double speed, float size) {
	}

	public record Sound(SoundEvent event, float volume, float pitch) {
	}

	public record Effect(List<Burst> bursts, List<Sound> sounds) {
		static final Effect EMPTY = new Effect(List.of(), List.of());
	}

	/** How high Launch shoots the body at 100% size, in blocks. */
	public static final double LAUNCH_HEIGHT = 8.0;

	private EffectRecipe() {
	}

	/** Played the moment the death starts. Lightning's bolt is handled separately. */
	public static Effect start(ModConfig.TargetSettings s) {
		List<Burst> bursts = new ArrayList<>();
		List<Sound> sounds = new ArrayList<>();
		switch (s.style) {
			case EXPLODE -> {
				bursts.add(new Burst(Kind.EXPLOSION, 1, 0, 1F));
				bursts.add(new Burst(Kind.DUST, 45, 0.35, 1.6F));
				bursts.add(new Burst(Kind.CRIT, 15, 0.5, 1F));
				sounds.add(new Sound(SoundEvents.GENERIC_EXPLODE.value(), 0.6F, 1.3F));
			}
			case CRYSTAL_SHATTER -> {
				// every particle follows the colour setting: the main colour plus lighter sparks
				bursts.add(new Burst(Kind.DUST, 55, 0.3, 2.0F));
				bursts.add(new Burst(Kind.SPARK, 30, 0.38, 1.4F));
				sounds.add(new Sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 0.6F));
				sounds.add(new Sound(SoundEvents.FIREWORK_ROCKET_BLAST, 0.8F, 0.8F));
			}
			case TOTEM_BURST -> {
				// no totem sound on purpose: in PvP that sound means "someone popped a totem"
				bursts.add(new Burst(Kind.TOTEM, 70, 0.5, 1F));
				sounds.add(new Sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 1.5F));
			}
			case LAUNCH -> sounds.add(new Sound(SoundEvents.FIREWORK_ROCKET_LAUNCH, 1.0F, 1.0F));
			default -> {
			}
		}
		if (s.soundMode != SoundMode.DEFAULT) {
			// Vanilla / Off: no extra sounds. Custom: your sound instead (works for every style)
			sounds.clear();
			if (s.soundMode == SoundMode.CUSTOM) sounds.add(new Sound(SoundList.event(s.customSound), 1.0F, 1.0F));
		}
		return scaled(new Effect(bursts, sounds), s);
	}

	/** Played when the duration ends. */
	public static Effect end(ModConfig.TargetSettings s) {
		if (s.style == DeathStyle.LAUNCH) {
			return scaled(new Effect(
					List.of(new Burst(Kind.FIREWORK, 80, 0.35, 1F), new Burst(Kind.DUST, 30, 0.3, 1.5F)),
					s.soundMode == SoundMode.DEFAULT
							? List.of(new Sound(SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 2.0F, 1.0F))
							: List.of()), s);
		}
		if (s.style.poofAtEnd) {
			// the vanilla poof cloud, not affected by the sliders
			return new Effect(List.of(new Burst(Kind.POOF, 20, 0.08, 1F)), List.of());
		}
		return Effect.EMPTY;
	}

	/** How far Launch has lifted the body (speeds up over time). */
	public static double launchOffset(ModConfig.TargetSettings s, float progress) {
		return LAUNCH_HEIGHT * (s.effectSize / 100.0) * progress * progress;
	}

	/** Applies the amount, speed, size and volume sliders. */
	private static Effect scaled(Effect effect, ModConfig.TargetSettings s) {
		double amount = s.particleAmount / 100.0;
		double speed = s.particleSpeed / 100.0;
		double size = s.effectSize / 100.0;
		double volume = s.soundVolume / 100.0 * ModConfig.get().masterVolume / 100.0; // tab volume x master volume
		List<Burst> bursts = new ArrayList<>();
		for (Burst b : effect.bursts()) {
			int count = b.kind() == Kind.EXPLOSION ? (amount > 0 ? 1 : 0) : (int) Math.round(b.count() * amount);
			if (count <= 0) continue;
			// bigger effect = bigger particles that also spread further
			bursts.add(new Burst(b.kind(), count, b.speed() * speed * Math.sqrt(size), (float) (b.size() * size)));
		}
		List<Sound> sounds = new ArrayList<>();
		for (Sound snd : effect.sounds()) {
			if (volume > 0) sounds.add(new Sound(snd.event(), (float) (snd.volume() * volume), snd.pitch()));
		}
		return new Effect(bursts, sounds);
	}
}
