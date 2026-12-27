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
		int id = ((Entity) (Object) this).getId();
		float factor = DeathSounds.boltVolume(id);
		if (factor <= 0F) return;
		if (!DeathSounds.isOurBolt(id)) { // real lightning: untouched
			level.playLocalSound(x, y, z, sound, source, volume, pitch, distanceDelay);
			return;
		}
		// Our lightning. Minecraft plays thunder at a huge volume (so it's heard far away), which made our
		// Volume slider do nothing. Thunder plays with no position at a set loudness instead, so Volume works.
		if (sound == net.minecraft.sounds.SoundEvents.LIGHTNING_BOLT_THUNDER) {
			DeathSounds.playUi(sound, DeathSounds.THUNDER_LOUDNESS * factor, pitch);
		} else if (rogo.deathanimations.client.WorldPreview.flatSound()) {
			DeathSounds.playUi(sound, 0.5F * factor, pitch); // the crack, like in the box
		} else {
			level.playLocalSound(x, y, z, sound, source, volume * factor, pitch, distanceDelay);
		}
	}
}
