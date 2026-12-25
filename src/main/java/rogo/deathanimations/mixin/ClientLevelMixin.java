package rogo.deathanimations.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import rogo.deathanimations.client.Corpses;

/** Keeps a dead body on screen when its duration is longer than vanilla's 1 second. */
@Mixin(ClientLevel.class)
public abstract class ClientLevelMixin {
	@Inject(method = "removeEntity", at = @At("HEAD"), cancellable = true)
	private void rda$keepBody(int id, Entity.RemovalReason reason, CallbackInfo ci) {
		Entity entity = ((ClientLevel) (Object) this).getEntity(id);
		if (entity != null && Corpses.shouldKeep(entity)) ci.cancel();
	}
}
