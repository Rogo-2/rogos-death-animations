package rogo.deathanimations.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
//? if >=26.2 {
import net.minecraft.world.entity.EntityTypes;
//?} else {
/*import net.minecraft.world.entity.EntityType;
*///?}

import java.util.Random;

/** Plays the effect recipes in the world. Everything here is only on your screen. */
public final class DeathEffects {
	private static final Random RANDOM = new Random();
	/** our own lightning bolts get negative ids, so they never clash with real entities from the server */
	private static int nextFakeId = -1_000_000;

	private DeathEffects() {
	}

	/** The mod's own client-only lightning bolts get ids from -1,000,000 down. */
	public static boolean isOurBolt(int id) {
		return id <= -1_000_000 && id > -2_000_000;
	}

	/** Called once, the moment an entity starts dying. */
	public static void onDeathStart(LivingEntity entity, ModConfig.TargetSettings settings) {
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null) return;
		DevLog.effect("world", "death start of " + entity.getType().getDescriptionId() + " #" + entity.getId() + ", style " + settings.style);
		Vec3 center = entity.position().add(0, entity.getBbHeight() / 2, 0);
		play(level, center, EffectRecipe.start(settings), settings, entity);

		if (settings.style == DeathStyle.LIGHTNING) {
			//? if >=26.2 {
			LightningBolt bolt = new LightningBolt(EntityTypes.LIGHTNING_BOLT, level);
			//?} else {
			/*LightningBolt bolt = new LightningBolt(EntityType.LIGHTNING_BOLT, level);
			*///?}
			bolt.setId(nextFakeId--);
			DeathSounds.setBoltVolume(bolt.getId(), DeathSounds.thunderVolume(settings)); // thunder at your volume (none unless Style's sound)
			bolt.setPos(entity.getX(), entity.getY(), entity.getZ());
			level.addEntity(bolt); // the bolt plays its own thunder on your side only
		}
	}

	/** Called once when the duration ends. (The poof cloud itself is played by Corpses.) */
	public static void onDeathEnd(LivingEntity entity, ModConfig.TargetSettings settings, Vec3 bodyPos) {
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null) return;
		DevLog.effect("world", "death end of " + entity.getType().getDescriptionId() + " #" + entity.getId() + ", style " + settings.style);
		double lift = settings.style == DeathStyle.LAUNCH ? EffectRecipe.launchOffset(settings, 1F) : 0;
		Vec3 middle = bodyPos.add(0, lift + entity.getBbHeight() / 2, 0);
		play(level, middle, EffectRecipe.end(settings), settings, entity); // (the poof itself is played by Corpses)
	}

	/** Launch: a few sparks at the flying body's feet, every tick (the trail). */
	public static void trail(LivingEntity entity, ModConfig.TargetSettings settings) {
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null) return;
		EffectRecipe.Effect effect = EffectRecipe.trail(settings);
		if (effect.bursts().isEmpty()) return;
		Vec3 frozenAt = settings.stopInPlace ? FrozenPoses.positionOf(entity) : null;
		Vec3 base = frozenAt != null ? frozenAt : entity.position();
		float progress = Math.min(1F, entity.deathTime / (float) settings.durationTicks);
		play(level, base.add(0, EffectRecipe.launchOffset(settings, progress), 0), effect, settings, entity);
	}

	private static void play(ClientLevel level, Vec3 center, EffectRecipe.Effect effect, ModConfig.TargetSettings settings, LivingEntity entity) {
		boolean flat = WorldPreview.flatSoundFor(entity); // the stage body, with Sound by distance off
		for (EffectRecipe.Burst burst : effect.bursts()) {
			for (int i = 0; i < burst.count(); i++) {
				double[] v = randomDirection(burst.speed());
				ParticleOptions particle = particleFor(burst, settings);
				if (particle == null) continue;
				if (!particleSettingAllows()) continue;
				EffectRecipe.Kind kind = burst.kind();
				boolean dust = kind == EffectRecipe.Kind.DUST || kind == EffectRecipe.Kind.SPARK || kind == EffectRecipe.Kind.SHARD;
				double k = burst.time(); // Speed: the same burst, played faster or slower
				Particle p;
				if (dust) {
					// Minecraft throws away the speed it's given for dust (random small speed, then 10% of it),
					// which kept the coloured particles in a clump. So set the speed ourselves after spawning.
					p = Minecraft.getInstance().particleEngine.createParticle(particle, center.x, center.y, center.z, 0, 0, 0);
					if (p == null) continue;
					if (kind == EffectRecipe.Kind.SHARD) { // thrown out and a bit up, then they fall with gravity and land
						p.setParticleSpeed(v[0] * DUST_SPEED * 1.4, v[1] * DUST_SPEED * 1.4 + 0.15, v[2] * DUST_SPEED * 1.4);
						((rogo.deathanimations.mixin.ParticleAccessor) p).rda$setGravity(0.9F);
					} else {
						p.setParticleSpeed(v[0] * DUST_SPEED, v[1] * DUST_SPEED, v[2] * DUST_SPEED);
					}
				} else {
					p = Minecraft.getInstance().particleEngine.createParticle(particle, center.x, center.y, center.z, v[0], v[1], v[2]);
					if (p == null) continue;
					if (burst.size() != 1F) p.scale(burst.size()); // Size (dust gets its size from its colour options instead)
					if (kind == EffectRecipe.Kind.TOTEM && settings.colorMode != ColorMode.AUTO
							&& p instanceof net.minecraft.client.particle.SimpleAnimatedParticle totem) {
						totem.setColor(EffectColor.pick(settings, RANDOM)); // Default keeps the real green and yellow
					}
				}
				if (k != 1.0) playFaster(p, k);
				if (k < 1.0) LANDS_AND_GOES.add(p); // slowed down: once it lands, it's done (no long wait on the ground)
			}
		}
		for (EffectRecipe.Sound sound : effect.sounds()) {
			DevLog.sound(flat ? "stage" : "world", sound.event(), sound.volume());
			if (flat) { // on the stage (Sound: Like the box): no fading with distance
				DeathSounds.playUi(sound.event(), sound.volume(), sound.pitch());
				continue;
			}
			float[] loud = EffectRecipe.loudness(sound.volume()); // over 100%: the same sound a few times at once
			for (int i = 0; i < (int) loud[1]; i++) {
				level.playLocalSound(center.x, center.y, center.z, sound.event(), SoundSource.PLAYERS,
						loud[0], sound.pitch(), false);
			}
		}
	}

	/**
	 * Plays a particle k times faster: same path, same distance, just quicker (k under 1 = slower).
	 * More speed, less slow-down per tick, more gravity per tick, shorter life.
	 */
	private static final java.util.Set<Particle> LANDS_AND_GOES = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

	/** For the particle mixin: true for a slowed-down particle of ours that should go soon after it lands. */
	public static boolean goesWhenLanded(Particle p) {
		return LANDS_AND_GOES.contains(p);
	}

	private static void playFaster(Particle p, double k) {
		var a = (rogo.deathanimations.mixin.ParticleAccessor) p;
		float f = a.rda$getFriction();
		double c = EffectRecipe.speedFactor(f, k);
		p.setParticleSpeed(a.rda$getXd() * c, a.rda$getYd() * c, a.rda$getZd() * c);
		a.rda$setFriction((float) Math.pow(f, k));
		a.rda$setGravity((float) (a.rda$getGravity() * k * k));
		p.setLifetime(Math.max(2, (int) Math.round(p.getLifetime() / k)));
	}

	/** Follows the player's Particles setting like Minecraft does (All, Decreased, Minimal). */
	private static boolean particleSettingAllows() {
		return switch (Minecraft.getInstance().options.particles().get()) {
			case ALL -> true;
			case DECREASED -> RANDOM.nextInt(3) != 0;
			case MINIMAL -> false;
		};
	}

	private static ParticleOptions particleFor(EffectRecipe.Burst burst, ModConfig.TargetSettings settings) {
		return switch (burst.kind()) {
			case DUST -> new DustParticleOptions(EffectColor.pick(settings, RANDOM), Math.min(4F, burst.size()));
			case SPARK -> new DustParticleOptions(EffectColor.lighten(EffectColor.pick(settings, RANDOM), 0.55F), Math.min(4F, burst.size()));
			case SHARD -> new DustParticleOptions(EffectColor.pick(settings, RANDOM), Math.min(4F, burst.size()));
			case SMOKE -> ParticleTypes.LARGE_SMOKE;
			case EMBER -> ParticleTypes.LAVA;
			case CRIT -> ParticleTypes.CRIT;
			case END_ROD -> ParticleTypes.END_ROD;
			case PORTAL -> ParticleTypes.REVERSE_PORTAL;
			case TOTEM -> ParticleTypes.TOTEM_OF_UNDYING;
			case FIREWORK -> ParticleTypes.FIREWORK;
			case EXPLOSION -> ParticleTypes.EXPLOSION;
			case POOF -> null; // handled by Corpses with the real vanilla poof
		};
	}

	/** Dust slows down less than other particles, so it needs less speed to fly as far. */
	private static final double DUST_SPEED = 0.5;

	/** A random direction on a sphere, with a random speed between 40% and 100%. */
	public static double[] randomDirection(double speed) {
		double theta = RANDOM.nextDouble() * Math.PI * 2;
		double phi = Math.acos(2 * RANDOM.nextDouble() - 1);
		double s = speed * (0.4 + RANDOM.nextDouble() * 0.6);
		return new double[]{Math.sin(phi) * Math.cos(theta) * s, Math.cos(phi) * s, Math.sin(phi) * Math.sin(theta) * s};
	}
}
