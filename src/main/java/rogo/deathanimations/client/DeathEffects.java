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
//? if >=26.1 {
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
		Vec3 center = entity.position().add(0, entity.getBbHeight() / 2, 0);
		play(level, center, EffectRecipe.start(settings), settings);

		if (settings.style == DeathStyle.LIGHTNING) {
			//? if >=26.1 {
			LightningBolt bolt = new LightningBolt(EntityTypes.LIGHTNING_BOLT, level);
			//?} else {
			/*LightningBolt bolt = new LightningBolt(EntityType.LIGHTNING_BOLT, level);
			*///?}
			bolt.setId(nextFakeId--);
			if (settings.soundMode != SoundMode.DEFAULT) DeathSounds.markSilentBolt(bolt.getId()); // no thunder
			bolt.setPos(entity.getX(), entity.getY(), entity.getZ());
			level.addEntity(bolt); // the bolt plays its own thunder on your side only
		}
	}

	/** Called once when the duration ends. (The poof cloud itself is played by Corpses.) */
	public static void onDeathEnd(LivingEntity entity, ModConfig.TargetSettings settings, Vec3 bodyPos) {
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null || settings.style != DeathStyle.LAUNCH) return;
		Vec3 top = bodyPos.add(0, EffectRecipe.launchOffset(settings, 1F) + entity.getBbHeight() / 2, 0);
		play(level, top, EffectRecipe.end(settings), settings);
	}

	private static void play(ClientLevel level, Vec3 center, EffectRecipe.Effect effect, ModConfig.TargetSettings settings) {
		for (EffectRecipe.Burst burst : effect.bursts()) {
			for (int i = 0; i < burst.count(); i++) {
				double[] v = randomDirection(burst.speed());
				ParticleOptions particle = particleFor(burst, settings);
				if (particle == null) continue;
				boolean dust = burst.kind() == EffectRecipe.Kind.DUST || burst.kind() == EffectRecipe.Kind.SPARK;
				if (!dust) {
					level.addParticle(particle, center.x, center.y, center.z, v[0], v[1], v[2]);
					continue;
				}
				// Minecraft throws away the speed it's given for dust (random small speed, then 10% of it),
				// which kept the coloured particles in a clump. So set the speed ourselves after spawning.
				Particle p = Minecraft.getInstance().particleEngine.createParticle(particle, center.x, center.y, center.z, 0, 0, 0);
				if (p != null) p.setParticleSpeed(v[0] * DUST_SPEED, v[1] * DUST_SPEED, v[2] * DUST_SPEED);
			}
		}
		for (EffectRecipe.Sound sound : effect.sounds()) {
			level.playLocalSound(center.x, center.y, center.z, sound.event(), SoundSource.PLAYERS,
					sound.volume(), sound.pitch(), false);
		}
	}

	private static ParticleOptions particleFor(EffectRecipe.Burst burst, ModConfig.TargetSettings settings) {
		return switch (burst.kind()) {
			case DUST -> new DustParticleOptions(EffectColor.pick(settings, RANDOM), Math.min(4F, burst.size()));
			case SPARK -> new DustParticleOptions(EffectColor.lighten(EffectColor.pick(settings, RANDOM), 0.55F), Math.min(4F, burst.size()));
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
