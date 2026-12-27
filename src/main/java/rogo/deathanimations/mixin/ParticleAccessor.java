package rogo.deathanimations.mixin;

import net.minecraft.client.particle.Particle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets the mod give particles gravity (crystal shards fall down instead of floating). */
@Mixin(Particle.class)
public interface ParticleAccessor {
	@Accessor("gravity")
	void rda$setGravity(float gravity);

	@Accessor("gravity")
	float rda$getGravity();

	@Accessor("friction")
	void rda$setFriction(float friction);

	@Accessor("friction")
	float rda$getFriction();

	@Accessor("xd")
	double rda$getXd();

	@Accessor("yd")
	double rda$getYd();

	@Accessor("zd")
	double rda$getZd();
}
