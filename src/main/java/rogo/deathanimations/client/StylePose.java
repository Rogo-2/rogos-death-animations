package rogo.deathanimations.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/**
 * Changes a dying entity's pose for its style. Used by the real game AND by the settings preview,
 * so both look the same.
 */
public final class StylePose {
	private StylePose() {
	}

	/**
	 * @param deathTime ticks since the death started (with fraction), 0 if not dying
	 * @return progress from 0 (death starts) to 1 (duration over)
	 */
	public static float apply(LivingEntityRenderState state, ModConfig.TargetSettings settings, float deathTime) {
		DeathStyle style = settings.style;
		float progress = Math.min(1F, Math.max(0F, deathTime / settings.durationTicks));
		DeathRenderState extra = (DeathRenderState) state;
		extra.rda$setStyle(style);
		extra.rda$setProgress(progress);

		if (!style.upright && !style.hidesBody && deathTime > 0F) {
			// Vanilla, Lightning, Totem burst: stretch the falling-over animation (normally 1 second) to the chosen duration.
			// Minecraft's tilt uses sqrt(deathTime - 1), so deathTime must never drop below 1,
			// otherwise the rotation becomes "not a number" and the model isn't drawn at all.
			state.deathTime = 1F + (Math.max(1F, deathTime) - 1F) * ModConfig.VANILLA_DURATION_TICKS / settings.durationTicks;
		} else {
			state.deathTime = deathTime;
		}
		if (style.upright) {
			state.deathTime = 0F;          // no falling-over tilt
			state.hasRedOverlay = false;   // no red damage flash
			state.walkAnimationSpeed = 0F; // legs stop moving
		}
		if (style == DeathStyle.LAUNCH) {
			state.bodyRot += progress * progress * 1080F; // spins faster and faster
		}
		return progress;
	}
}
