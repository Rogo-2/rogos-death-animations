package rogo.deathanimations.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import rogo.deathanimations.client.WorldPreview;

/** During a preview the sky shows the weather you picked (only on your screen). */
@Mixin(Level.class)
public abstract class PreviewWeatherMixin {
	@Inject(method = "getRainLevel", at = @At("RETURN"), cancellable = true)
	private void rda$previewRain(float partialTick, CallbackInfoReturnable<Float> cir) {
		if ((Object) this instanceof ClientLevel) cir.setReturnValue(WorldPreview.previewRain(cir.getReturnValue()));
	}

	@Inject(method = "getThunderLevel", at = @At("RETURN"), cancellable = true)
	private void rda$previewThunder(float partialTick, CallbackInfoReturnable<Float> cir) {
		if ((Object) this instanceof ClientLevel) cir.setReturnValue(WorldPreview.previewThunder(cir.getReturnValue()));
	}
}
