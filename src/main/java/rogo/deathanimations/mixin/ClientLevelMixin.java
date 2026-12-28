package rogo.deathanimations.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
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

	/** An entity comes back after you respawn: our frozen copy of it makes room. */
	@Inject(method = "addEntity", at = @At("HEAD"))
	private void rda$replaceFrozen(Entity entity, CallbackInfo ci) {
		OwnDeath.replaceFrozen(entity);
	}

	@Inject(method = "playSound(DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZJ)V",
			at = @At("HEAD"), cancellable = true)
	private void rda$muteDeathSound(double x, double y, double z, SoundEvent sound, SoundSource source,
									float volume, float pitch, boolean distanceDelay, long seed, CallbackInfo ci) {
		if (rda$replaying) return;
		ClientLevel level = (ClientLevel) (Object) this;
		if (DeathSounds.shouldMute(level, x, y, z, sound)) {
			ci.cancel();
			return;
		}
		// Minecraft's death sound plays: at the tab's volume (and the Master volume)
		float factor = DeathSounds.vanillaVolume(level, x, y, z, sound);
		if (factor >= 0F && factor != 1F) {
			ci.cancel();
			if (factor <= 0F) return;
			rda$replaying = true;
			try {
				this.playSound(x, y, z, sound, source, volume * factor, pitch, distanceDelay, seed);
			} finally {
				rda$replaying = false;
			}
		}
	}

	@Unique
	private static boolean rda$replaying = false;

	@Shadow
	private void playSound(double x, double y, double z, SoundEvent sound, SoundSource source,
						   float volume, float pitch, boolean distanceDelay, long seed) {
	}
}
