package rogo.deathanimations.mixin;

import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import rogo.deathanimations.client.DeathCamera;
//? if <26.1 {
/*import net.minecraft.world.entity.Entity;
*///?}

/** Moves the camera for the death camera, after Minecraft has placed it normally. */
@Mixin(Camera.class)
public abstract class CameraMixin {
	@Shadow
	private boolean detached;

	@Shadow
	protected abstract void setPosition(Vec3 position);

	@Shadow
	protected abstract void setRotation(float yRot, float xRot);

	//? if >=26.1 {
	@Inject(method = "alignWithEntity", at = @At("TAIL"))
	private void rda$deathCamera(float partialTick, CallbackInfo ci) {
		rda$apply(partialTick);
	}
	//?}
	//? if >=1.21.11 <26.1 {
	/*@Inject(method = "setup", at = @At("TAIL"))
	private void rda$deathCamera(net.minecraft.world.level.Level level, Entity entity, boolean detached, boolean mirrored, float partialTick, CallbackInfo ci) {
		rda$apply(partialTick);
	}
	*///?}
	//? if <1.21.11 {
	/*@Inject(method = "setup", at = @At("TAIL"))
	private void rda$deathCamera(net.minecraft.world.level.BlockGetter level, Entity entity, boolean detached, boolean mirrored, float partialTick, CallbackInfo ci) {
		rda$apply(partialTick);
	}
	*///?}

	private void rda$apply(float partialTick) {
		DeathCamera.Pose pose = DeathCamera.pose(partialTick);
		if (pose == null) return;
		this.setRotation(pose.yaw(), pose.pitch());
		this.setPosition(pose.position());
		if (pose.detached()) this.detached = true; // so your own body is drawn
	}
}
