package rogo.deathanimations.mixin;

import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import rogo.deathanimations.client.DeathCamera;

/** While the death / respawn camera is moving, your mouse doesn't turn you. */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
	@Inject(method = "turnPlayer", at = @At("HEAD"), cancellable = true)
	private void rda$lockMouse(double movementTime, CallbackInfo ci) {
		if (DeathCamera.controlsView()) ci.cancel();
	}
}
