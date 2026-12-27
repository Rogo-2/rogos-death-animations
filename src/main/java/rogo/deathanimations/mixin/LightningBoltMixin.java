package rogo.deathanimations.mixin;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import rogo.deathanimations.client.DeathSounds;

/** No thunder from our own lightning when the sound setting isn't Default. Real lightning is untouched. */
@Mixin(LightningBolt.class)
public abstract class LightningBoltMixin {
	@Redirect(method = "tick", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/Level;playLocalSound(DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZ)V"))
	private void rda$maybeSilent(Level level, double x, double y, double z, SoundEvent sound, SoundSource source,
								 float volume, float pitch, boolean distanceDelay) {
		float factor = DeathSounds.boltVolume(((Entity) (Object) this).getId());
		if (factor <= 0F) return;
		level.playLocalSound(x, y, z, sound, source, volume * factor, pitch, distanceDelay);
	}
}
