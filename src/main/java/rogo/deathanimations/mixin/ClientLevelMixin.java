package rogo.deathanimations.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import rogo.deathanimations.client.Corpses;
import rogo.deathanimations.client.DeathSounds;
import rogo.deathanimations.client.OwnDeath;

/** Keeps dead bodies on screen longer, and mutes death sounds when the sound setting is Off. */
@Mixin(ClientLevel.class)
public abstract class ClientLevelMixin {
	@Inject(method = "removeEntity", at = @At("HEAD"), cancellable = true)
	private void rda$keepBody(int id, Entity.RemovalReason reason, CallbackInfo ci) {
		Entity entity = ((ClientLevel) (Object) this).getEntity(id);
		if (OwnDeath.freezeInsteadOfRemove(entity) || (entity != null && Corpses.shouldKeep(entity))) ci.cancel();
	}

	@Inject(method = "playSound(DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZJ)V",
			at = @At("HEAD"), cancellable = true)
	private void rda$muteDeathSound(double x, double y, double z, SoundEvent sound, SoundSource source,
									float volume, float pitch, boolean distanceDelay, long seed, CallbackInfo ci) {
		if (DeathSounds.shouldMute((ClientLevel) (Object) this, x, y, z, sound)) ci.cancel();
	}
}
