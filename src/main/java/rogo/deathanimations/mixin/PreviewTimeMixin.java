package rogo.deathanimations.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import rogo.deathanimations.client.WorldPreview;

/** During a preview the sky shows the time of day you picked (only on your screen). */
//? if >=26.3 {
/*@Mixin(targets = "net.minecraft.client.ClientClockManager$ClientClockInstance")
public abstract class PreviewTimeMixin {
	@Inject(method = "totalTicks", at = @At("RETURN"), cancellable = true)
	private void rda$previewTime(CallbackInfoReturnable<Long> cir) {
		cir.setReturnValue(WorldPreview.previewTime(cir.getReturnValue()));
	}
}
*///?}
//? if >=26.1 <26.3 {
/*@Mixin(targets = "net.minecraft.client.ClientClockManager")
public abstract class PreviewTimeMixin {
	@Inject(method = "getTotalTicks", at = @At("RETURN"), cancellable = true)
	private void rda$previewTime(CallbackInfoReturnable<Long> cir) {
		cir.setReturnValue(WorldPreview.previewTime(cir.getReturnValue()));
	}
}
*///?}
//? if <26.1 {
@Mixin(targets = "net.minecraft.client.multiplayer.ClientLevel$ClientLevelData")
public abstract class PreviewTimeMixin {
	@Inject(method = "getDayTime", at = @At("RETURN"), cancellable = true)
	private void rda$previewTime(CallbackInfoReturnable<Long> cir) {
		cir.setReturnValue(WorldPreview.previewTime(cir.getReturnValue()));
	}
}
//?}
