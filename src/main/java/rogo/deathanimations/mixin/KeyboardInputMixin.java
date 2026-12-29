package rogo.deathanimations.mixin;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import rogo.deathanimations.client.WorldPreview;

/** During the camera preview you can't walk, jump or sneak, so you stay where the body is. */
@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin extends ClientInput {
	@Inject(method = "tick", at = @At("TAIL"))
	private void rda$freezeDuringPreview(CallbackInfo ci) {
		if (WorldPreview.locksMovement()) {
			this.keyPresses = Input.EMPTY;
			//? if >=1.21.5 {
			this.moveVector = Vec2.ZERO;
			//?} else {
			/*this.leftImpulse = 0F;
			this.forwardImpulse = 0F;
			*///?}
		}
	}
}
