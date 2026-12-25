package rogo.deathanimations.mixin;

import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import rogo.deathanimations.client.DeathEffects;
import rogo.deathanimations.client.DeathRenderState;
import rogo.deathanimations.client.DeathStyle;
import rogo.deathanimations.client.DeathStyles;
import rogo.deathanimations.client.FrozenPoses;
import rogo.deathanimations.client.ModConfig;

/**
 * Changes how dying entities are drawn:
 * - Freeze: no tilt, no red flash, no movement
 * - Fade out: no tilt, slowly becomes see-through, armor and held items hidden
 * - Stop in place: the body stays where it died instead of sliding
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
			at = @At("TAIL"))
	private void rda$applyDeathStyle(LivingEntity entity, LivingEntityRenderState state, float partialTick, CallbackInfo ci) {
		DeathRenderState extra = (DeathRenderState) state;
		ModConfig.TargetSettings settings = DeathStyles.settingsFor(entity);
		if (settings == null) {
			extra.rda$setStyle(DeathStyle.VANILLA);
			extra.rda$setProgress(0F);
			return;
		}

		DeathStyle style = settings.style;
		extra.rda$setStyle(style);
		extra.rda$setProgress(Math.min(1F, Math.max(0F, state.deathTime / settings.durationTicks)));

		if (style == DeathStyle.VANILLA && state.deathTime > 0F) {
			// Stretch the falling-over animation (normally 1 second) to the chosen duration.
			// Minecraft's tilt uses sqrt(deathTime - 1), so deathTime must never drop below 1,
			// otherwise the rotation becomes "not a number" and the model isn't drawn at all.
			state.deathTime = 1F + (state.deathTime - 1F) * ModConfig.VANILLA_DURATION_TICKS / settings.durationTicks;
		}
		if (style.upright) {
			state.deathTime = 0F;          // no falling-over tilt
			state.hasRedOverlay = false;   // no red damage flash
			state.walkAnimationSpeed = 0F; // legs stop moving
		}
		if (settings.stopInPlace && !style.hidesBody) {
			FrozenPoses.apply(entity, state, style == DeathStyle.FREEZE);
		}
		if (style == DeathStyle.LAUNCH) {
			float progress = extra.rda$getProgress();
			state.y += DeathEffects.launchOffset(progress); // shoots up, faster and faster
			state.bodyRot += progress * progress * 1080F;   // and spins
		}
	}

	/** Fade out: the body gets more see-through as the death goes on. */
	@Inject(method = "getModelTint", at = @At("RETURN"), cancellable = true)
	private void rda$fadeTint(LivingEntityRenderState state, CallbackInfoReturnable<Integer> cir) {
		DeathRenderState extra = (DeathRenderState) state;
		if (extra.rda$getStyle() != DeathStyle.FADE) return;
		float visible = 1F - extra.rda$getProgress();
		int tint = cir.getReturnValueI();
		int alpha = Math.round(ARGB.alpha(tint) * visible);
		cir.setReturnValue(ARGB.color(alpha, tint & 0xFFFFFF));
	}

	/** Fade out: use Minecraft's see-through drawing mode (the one used for invisible teammates). */
	@ModifyVariable(method = "getRenderType", at = @At("HEAD"), ordinal = 1, argsOnly = true)
	private boolean rda$fadeTranslucent(boolean translucent, LivingEntityRenderState state,
										boolean bodyVisible, boolean originalTranslucent, boolean glowing) {
		return translucent || ((DeathRenderState) state).rda$getStyle() == DeathStyle.FADE;
	}

	/** Fade out: armor, capes and held items would stay solid, so hide them. */
	@Inject(method = "shouldRenderLayers", at = @At("RETURN"), cancellable = true)
	private void rda$hideLayersWhileFading(LivingEntityRenderState state, CallbackInfoReturnable<Boolean> cir) {
		if (((DeathRenderState) state).rda$getStyle() == DeathStyle.FADE) cir.setReturnValue(false);
	}
}
