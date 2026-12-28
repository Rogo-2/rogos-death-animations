package rogo.deathanimations.mixin;

import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import rogo.deathanimations.client.DevLog;
//? if >=1.21.6 {
/*import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
*///?} else {
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//?}

/** Test client only: logs every button click sound and which widget played it (to track down double clicks). */
@Mixin(SoundManager.class)
public abstract class ClickSoundLogMixin {
	//? if >=1.21.6 {
	/*@Inject(method = "play(Lnet/minecraft/client/resources/sounds/SoundInstance;)Lnet/minecraft/client/sounds/SoundEngine$PlayResult;", at = @At("HEAD"))
	private void rda$logClick(SoundInstance sound, CallbackInfoReturnable<?> cir) {
		DevLog.click(sound);
	}
	*///?} else {
	@Inject(method = "play(Lnet/minecraft/client/resources/sounds/SoundInstance;)V", at = @At("HEAD"))
	private void rda$logClick(SoundInstance sound, CallbackInfo ci) {
		DevLog.click(sound);
	}
	//?}
}
