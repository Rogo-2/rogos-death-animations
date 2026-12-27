package rogo.deathanimations.mixin;

import net.minecraft.client.particle.Particle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import rogo.deathanimations.client.PreviewStage;

/** The preview stage has no real blocks: particles land on its floor instead of falling through. */
@Mixin(Particle.class)
public abstract class ParticleMixin {
	@Shadow protected double x;
	@Shadow protected double y;
	@Shadow protected double z;
	@Shadow protected double yd;
	@Shadow protected boolean onGround;
	@Shadow protected int age;
	@Shadow protected int lifetime;
	@org.spongepowered.asm.mixin.Unique private boolean rda$landed;

	@Shadow
	public abstract void setPos(double x, double y, double z);

	/** A slowed-down death particle disappears soon after it lands instead of lying there for a long time. */
	@Inject(method = "tick", at = @At("TAIL"))
	private void rda$goWhenLanded(CallbackInfo ci) {
		if (this.onGround && rogo.deathanimations.client.DeathEffects.goesWhenLanded((Particle) (Object) this)) {
			if (!rda$landed) this.lifetime = Math.min(this.lifetime, this.age + 20); // lies there a second, then goes
			rda$landed = true;
		}
	}

	@Inject(method = "move", at = @At("RETURN"))
	private void rda$stageFloor(double dx, double dy, double dz, CallbackInfo ci) {
		double floor = PreviewStage.floorY();
		if (Double.isNaN(floor)) return;
		if (this.y < floor + 0.05 && this.y > floor - 4) { // (same height it's put at, so it doesn't bob up and down)
			this.setPos(this.x, floor + 0.05, this.z); // a little above, so it sits on the grass instead of half inside it
			this.yd = 0;
			this.onGround = true; // slides and stops like on real ground
		}
	}
}
