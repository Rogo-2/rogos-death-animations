package rogo.deathanimations.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
//? if >=26.1 {
import net.minecraft.world.entity.EntityTypes;
//?} else {
/*import net.minecraft.world.entity.EntityType;
*///?}
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.Random;

/** The particles, sounds and lightning for each style. Everything here is only on your screen. */
public final class DeathEffects {
	private static final Random RANDOM = new Random();
	/** our own lightning bolts get negative ids, so they never clash with real entities from the server */
	private static int nextFakeId = -1_000_000;

	/** How high Launch shoots the body, in blocks. */
	public static final double LAUNCH_HEIGHT = 8.0;

	private DeathEffects() {
	}

	/** Called once, the moment an entity starts dying. */
	public static void onDeathStart(LivingEntity entity, ModConfig.TargetSettings settings) {
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null) return;
		Vec3 center = entity.position().add(0, entity.getBbHeight() / 2, 0);
		EffectColor color = ModConfig.get().effectColor;

		switch (settings.style) {
			case EXPLODE -> {
				level.addParticle(ParticleTypes.EXPLOSION, center.x, center.y, center.z, 0, 0, 0);
				burst(level, center, 45, 0.35, () -> new DustParticleOptions(color.pick(DeathStyle.EXPLODE, RANDOM), 1.6F));
				burst(level, center, 15, 0.5, () -> ParticleTypes.CRIT);
				sound(level, center, SoundEvents.GENERIC_EXPLODE.value(), 0.6F, 1.3F);
			}
			case CRYSTAL_SHATTER -> {
				burst(level, center, 50, 0.3, () -> new DustParticleOptions(color.pick(DeathStyle.CRYSTAL_SHATTER, RANDOM), 1.3F));
				burst(level, center, 20, 0.25, () -> ParticleTypes.END_ROD);
				burst(level, center, 25, 0.6, () -> ParticleTypes.REVERSE_PORTAL);
				sound(level, center, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 0.6F);
				sound(level, center, SoundEvents.FIREWORK_ROCKET_BLAST, 0.8F, 0.8F);
			}
			case TOTEM_BURST -> {
				// no totem sound on purpose: in PvP that sound means "someone popped a totem"
				burst(level, center, 70, 0.5, () -> ParticleTypes.TOTEM_OF_UNDYING);
				sound(level, center, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 1.5F);
			}
			case LIGHTNING -> {
				//? if >=26.1 {
				LightningBolt bolt = new LightningBolt(EntityTypes.LIGHTNING_BOLT, level);
				//?} else {
				/*LightningBolt bolt = new LightningBolt(EntityType.LIGHTNING_BOLT, level);
				*///?}
				bolt.setId(nextFakeId--);
				bolt.setPos(entity.getX(), entity.getY(), entity.getZ());
				level.addEntity(bolt); // the bolt plays its own thunder on your side only
			}
			case LAUNCH -> sound(level, center, SoundEvents.FIREWORK_ROCKET_LAUNCH, 1.0F, 1.0F);
			default -> {
			}
		}
	}

	/** Called once when the duration ends. */
	public static void onDeathEnd(LivingEntity entity, ModConfig.TargetSettings settings, Vec3 bodyPos) {
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null || settings.style != DeathStyle.LAUNCH) return;
		Vec3 top = bodyPos.add(0, LAUNCH_HEIGHT + entity.getBbHeight() / 2, 0);
		burst(level, top, 80, 0.35, () -> ParticleTypes.FIREWORK);
		burst(level, top, 30, 0.3, () -> new DustParticleOptions(ModConfig.get().effectColor == EffectColor.AUTO
				? 0xFFD02A : ModConfig.get().effectColor.pick(DeathStyle.LAUNCH, RANDOM), 1.5F));
		sound(level, top, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 2.0F, 1.0F);
	}

	/** How far Launch has lifted the body (0 at the start, LAUNCH_HEIGHT at the end, speeding up). */
	public static double launchOffset(float progress) {
		return LAUNCH_HEIGHT * progress * progress;
	}

	private static void burst(ClientLevel level, Vec3 center, int count, double speed,
							  java.util.function.Supplier<ParticleOptions> particle) {
		for (int i = 0; i < count; i++) {
			// random direction on a sphere
			double theta = RANDOM.nextDouble() * Math.PI * 2;
			double phi = Math.acos(2 * RANDOM.nextDouble() - 1);
			double s = speed * (0.4 + RANDOM.nextDouble() * 0.6);
			double dx = Math.sin(phi) * Math.cos(theta) * s;
			double dy = Math.cos(phi) * s;
			double dz = Math.sin(phi) * Math.sin(theta) * s;
			level.addParticle(particle.get(), center.x, center.y, center.z, dx, dy, dz);
		}
	}

	private static void sound(ClientLevel level, Vec3 pos, SoundEvent sound, float volume, float pitch) {
		level.playLocalSound(pos.x, pos.y, pos.z, sound, SoundSource.PLAYERS, volume, pitch, false);
	}
}
