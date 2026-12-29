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
import rogo.deathanimations.client.EffectRecipe;
import rogo.deathanimations.client.StylePose;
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
		extra.rda$setOffset(0, 0, 0);
		double startX = state.x, startY = state.y, startZ = state.z;
		ModConfig.TargetSettings settings = DeathStyles.settingsFor(entity);
		if (settings == null) {
			extra.rda$setStyle(DeathStyle.VANILLA);
			extra.rda$setProgress(0F);
			return;
		}

		DeathStyle style = settings.style;
		boolean dying = state.deathTime > 0F || DeathStyles.isDying(entity);
		float progress = StylePose.apply(state, settings, dying ? Math.max(state.deathTime, 0F) : 0F);

		if (settings.stopInPlace && !style.hidesBody) {
			FrozenPoses.apply(entity, state, style == DeathStyle.FREEZE);
		}
		if (style == DeathStyle.LAUNCH) {
			state.y += EffectRecipe.launchOffset(settings, progress); // shoots up, faster and faster
		}
		extra.rda$setOffset(state.x - startX, state.y - startY, state.z - startZ);
	}

	//? if <1.21.9 {
	/*/^ Before 1.21.9 Minecraft draws the body at the entity's real position, not the render state's, so move it here ^/
	@Inject(method = "render(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
			at = @At("HEAD"))
	private void rda$moveBody(LivingEntityRenderState state, com.mojang.blaze3d.vertex.PoseStack pose,
							  net.minecraft.client.renderer.MultiBufferSource buffers, int light, CallbackInfo ci) {
		double[] offset = ((DeathRenderState) state).rda$getOffset();
		if (offset[0] != 0 || offset[1] != 0 || offset[2] != 0) pose.translate(offset[0], offset[1], offset[2]);
	}
	*///?}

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
