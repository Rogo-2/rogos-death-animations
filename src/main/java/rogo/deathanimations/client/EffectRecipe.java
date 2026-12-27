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
	public enum Kind {DUST, SPARK, CRIT, END_ROD, PORTAL, TOTEM, FIREWORK, EXPLOSION, POOF,
		/** coloured bits that fall down with gravity (crystal shards) */ SHARD,
		/** big grey smoke that drifts up */ SMOKE,
		/** glowing bits that pop up and fall (blast debris) */ EMBER}

	/** A burst of particles flying out in every direction. Speed in blocks per tick, size 1 = normal. */
	/**
	 * One group of particles. time = how fast it plays: 2 = the same burst (same distance) in half the time.
	 */
	public record Burst(Kind kind, int count, double speed, float size, double time) {
		public Burst(Kind kind, int count, double speed, float size) {
			this(kind, count, speed, size, 1.0);
		}
	}

	public record Sound(SoundEvent event, float volume, float pitch) {
	}

	public record Effect(List<Burst> bursts, List<Sound> sounds) {
		static final Effect EMPTY = new Effect(List.of(), List.of());
	}

	/** How high Launch shoots the body at 100% size, in blocks. */

	private EffectRecipe() {
	}

	/** Played the moment the death starts. Lightning's bolt is handled separately. */
	public static Effect start(ModConfig.TargetSettings s) {
		List<Burst> bursts = new ArrayList<>();
		List<Sound> sounds = new ArrayList<>();
		switch (s.style) {
			case EXPLODE -> {
				// a real blast: a puff, smoke going up, glowing debris popping out and falling, and fiery bits
				// (still looks like a blast for people who turned explosion particles off)
				bursts.add(new Burst(Kind.EXPLOSION, 1, 0, 1.2F));
				bursts.add(new Burst(Kind.SMOKE, 16, 0.08, 1F));
				bursts.add(new Burst(Kind.EMBER, 10, 0, 1F));
				bursts.add(new Burst(Kind.DUST, 25, 0.3, 1.4F));
				sounds.add(new Sound(SoundEvents.GENERIC_EXPLODE.value(), 0.7F, 1.0F));
			}
			case CRYSTAL_SHATTER -> {
				// breaking glass: shards fly out and fall down, a few sparkles stay in the air (no explosion particles)
				bursts.add(new Burst(Kind.SHARD, 40, 0.35, 1.6F));
				bursts.add(new Burst(Kind.SPARK, 15, 0.3, 1.2F));
				bursts.add(new Burst(Kind.END_ROD, 8, 0.12, 1F));
				sounds.add(new Sound(SoundList.event("minecraft:block.glass.break"), 0.9F, 1.2F));
				sounds.add(new Sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 0.8F));
			}
			case TOTEM_BURST -> {
				bursts.add(new Burst(Kind.TOTEM, 70, 0.5, 1F));
				sounds.add(new Sound(SoundEvents.TOTEM_USE, 0.8F, 1.0F)); // the totem pop (pick another sound if you don't want it)
			}
			case LAUNCH -> sounds.add(new Sound(SoundEvents.FIREWORK_ROCKET_LAUNCH, 1.0F, 1.0F));
			case FREEZE -> sounds.add(new Sound(SoundEvents.PLAYER_HURT_FREEZE, 0.6F, 1.2F)); // freezing up (the crack comes when it breaks)
			case FADE -> sounds.add(new Sound(SoundEvents.BEACON_DEACTIVATE, 0.7F, fadePitch(s))); // a soft "power off", slower when the fade is longer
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

	/** Launch's trail, every tick while the body flies up (Trail on). Follows Amount, Size and Colour. */
	public static Effect trail(ModConfig.TargetSettings s) {
		if (s.style != DeathStyle.LAUNCH || !s.launchTrail) return Effect.EMPTY;
		return scaled(new Effect(List.of(new Burst(Kind.DUST, 2, 0.04, 1.2F), new Burst(Kind.FIREWORK, 1, 0.03, 1F)), List.of()), s);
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
			// the vanilla poof cloud, not affected by the sliders; Freeze also cracks like ice when it breaks
			List<Sound> sounds = new ArrayList<>();
			if (s.style == DeathStyle.FREEZE && s.soundMode == SoundMode.DEFAULT) {
				double volume = s.soundVolume / 100.0 * ModConfig.master() / 100.0;
				sounds.add(new Sound(SoundList.event("minecraft:block.glass.break"), (float) (0.7 * volume), 1.5F));
			}
			return new Effect(List.of(new Burst(Kind.POOF, 20, 0.08, 1F)), sounds);
		}
		return Effect.EMPTY;
	}

	/**
	 * How much to multiply a particle's start speed by so it flies the same distance k times faster.
	 * Minecraft slows particles down in steps (speed x friction each tick), so plain "k times the speed"
	 * flew further when slow and shorter when fast; this keeps the distance the same.
	 */
	public static double speedFactor(double friction, double k) {
		if (friction <= 0.001 || friction >= 0.9999) return k;
		double fk = Math.pow(friction, k);
		return friction * (1 - fk) / ((1 - friction) * fk);
	}

	/** Extra ticks a preview waits when Speed is low, so slow particles can finish (land) before it ends. */
	public static int slowParticleExtra(ModConfig.TargetSettings s) {
		if (!s.style.hasParticles) return 0;
		double k = Math.max(0.2, s.particleSpeed / 100.0);
		return k >= 1 ? 0 : (int) Math.ceil(25 / k - 25); // time for slow particles to land and lie there a second
	}

	/** Fade away's sound gets lower and slower the longer the fade is (1.3 at 1 second, 0.65 at 2 seconds, never under 0.6). */
	private static float fadePitch(ModConfig.TargetSettings s) {
		return (float) Math.max(0.6, Math.min(2.0, 1.3 * 20.0 / Math.max(1, s.durationTicks)));
	}

	/**
	 * Minecraft can't play one sound louder than 100%, so a louder volume plays the same sound
	 * a few times at once (each one 100% or less). Returns the volume per copy and how many copies.
	 */
	public static float[] loudness(float volume) {
		int copies = Math.max(1, Math.min(4, (int) Math.ceil(volume - 0.001)));
		return new float[]{volume / copies, copies};
	}

	/** How far Launch has lifted the body (speeds up over time). Height is its own setting (not Size). */
	public static double launchOffset(ModConfig.TargetSettings s, float progress) {
		return s.launchHeight * progress * progress;
	}

	/** Applies the amount, speed, size and volume sliders. */
	private static Effect scaled(Effect effect, ModConfig.TargetSettings s) {
		double amount = s.particleAmount / 100.0;
		double speed = s.particleSpeed / 100.0;
		double size = s.effectSize / 100.0;
		double volume = s.soundVolume / 100.0 * ModConfig.master() / 100.0; // tab volume x master volume
		List<Burst> bursts = new ArrayList<>();
		for (Burst b : effect.bursts()) {
			int count = b.kind() == Kind.EXPLOSION ? (amount > 0 ? 1 : 0) : (int) Math.round(b.count() * amount);
			if (count <= 0) continue;
			// Size = bigger particles that also spread a bit further; Speed = the same burst played faster or slower
			bursts.add(new Burst(b.kind(), count, b.speed() * Math.sqrt(size), (float) (b.size() * size), Math.max(0.2, speed)));
		}
		List<Sound> sounds = new ArrayList<>();
		for (Sound snd : effect.sounds()) {
			if (volume > 0) sounds.add(new Sound(snd.event(), (float) (snd.volume() * volume), snd.pitch()));
		}
		return new Effect(bursts, sounds);
	}
}
