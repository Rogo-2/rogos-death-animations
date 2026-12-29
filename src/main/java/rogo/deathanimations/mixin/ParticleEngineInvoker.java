package rogo.deathanimations.mixin;

import net.minecraft.client.particle.ParticleEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Clearing all particles (private before 1.21.9), and the particle pictures before 1.21.9. */
@Mixin(ParticleEngine.class)
public interface ParticleEngineInvoker {
	@Invoker("clearParticles")
	void rda$clearParticles();

	//? if <1.21.9 {
	/*// before 1.21.9 the particle pictures belong to the particle engine
	@org.spongepowered.asm.mixin.gen.Accessor("textureAtlas")
	net.minecraft.client.renderer.texture.TextureAtlas rda$particleAtlas();
	*///?}
}
