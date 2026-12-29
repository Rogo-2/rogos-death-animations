package rogo.deathanimations.mixin;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.sounds.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import rogo.deathanimations.client.DevLog;

/** Test client only: logs which widget played a click sound, and whether on press or release (to track down double clicks). */
@Mixin(AbstractWidget.class)
public abstract class ClickSoundLogMixin {
	@Inject(method = "playDownSound", at = @At("HEAD"))
	private void rda$logClick(SoundManager sounds, CallbackInfo ci) {
		DevLog.click((AbstractWidget) (Object) this);
	}
}
