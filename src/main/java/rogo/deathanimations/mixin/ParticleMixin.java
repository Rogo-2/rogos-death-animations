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

	@Shadow
	public abstract void setPos(double x, double y, double z);

	@Inject(method = "move", at = @At("RETURN"))
	private void rda$stageFloor(double dx, double dy, double dz, CallbackInfo ci) {
		double floor = PreviewStage.floorY();
		if (Double.isNaN(floor)) return;
		if (this.y < floor && this.y > floor - 4) {
			this.setPos(this.x, floor, this.z);
			this.yd = 0;
			this.onGround = true; // slides and stops like on real ground
		}
	}
}
