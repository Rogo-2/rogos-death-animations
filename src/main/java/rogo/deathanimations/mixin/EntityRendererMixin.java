package rogo.deathanimations.mixin;

import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import rogo.deathanimations.client.Corpses;
import rogo.deathanimations.client.DeathStyle;
import rogo.deathanimations.client.DeathStyles;
import rogo.deathanimations.client.FrozenPoses;
import rogo.deathanimations.client.WorldPreview;

/** Hides dying entities: right away for None, or when their duration is over. */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {
	//? if >=26.1 {
	@Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
	private void rda$hideDead(Entity entity, Frustum frustum, double camX, double camY, double camZ, float partialTick,
							  CallbackInfoReturnable<Boolean> cir) {
		rda$check(entity, cir);
	}
	//?} else {
	/*@Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
	private void rda$hideDead(Entity entity, Frustum frustum, double camX, double camY, double camZ,
							  CallbackInfoReturnable<Boolean> cir) {
		rda$check(entity, cir);
	}
	*///?}

	private static void rda$check(Entity entity, CallbackInfoReturnable<Boolean> cir) {
		if (!(entity instanceof LivingEntity living)) return;
		// camera preview: the body standing in your place is drawn, not you
		if ((entity == Minecraft.getInstance().player && WorldPreview.hidesYou()) || WorldPreview.hidesDummy(entity)) {
			cir.setReturnValue(false);
			return;
		}
		// None: never drawn. Other styles: hidden once their duration is over.
		if (DeathStyles.styleFor(living).hidesBody
				|| (DeathStyles.isDying(living) && Corpses.isFinished(living))) {
			cir.setReturnValue(false);
		}
		// Minecraft checks if the REAL entity is on screen, but a frozen body (or one launched into the sky)
		// is drawn somewhere else. Always draw those, so they never flicker or vanish.
		else if (DeathStyles.isDying(living)
				&& (FrozenPoses.positionOf(living) != null || DeathStyles.styleFor(living) == DeathStyle.LAUNCH)) {
			cir.setReturnValue(true);
		}
	}
}
