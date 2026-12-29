package rogo.deathanimations.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import rogo.deathanimations.client.Gfx;
import rogo.deathanimations.client.ScreenEffects;
import rogo.deathanimations.client.ScreenFade;
import rogo.deathanimations.client.Screens;
//? if >=26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?} else {
/*import net.minecraft.client.gui.GuiGraphics;
*///?}
//? if >=26.2 {
import net.minecraft.client.gui.Hud;
//?} else {
/*import net.minecraft.client.gui.Gui;
*///?}
//? if <26.4 {
/*import net.minecraft.client.DeltaTracker;
*///?}

/**
 * Draws the fade to black over the game (when no screen is open; screens draw it themselves),
 * and hides the crosshair and chat while a preview plays.
 * The HUD class and its methods changed a few times: 26.4 (Hud, no frame time), 26.2-26.3 (Hud),
 * 26.1 (Gui, "extract" names), 1.21 (Gui, "render" names).
 */
//? if >=26.2 {
@Mixin(Hud.class)
//?} else {
/*@Mixin(Gui.class)
*///?}
public abstract class HudMixin {
	//? if >=26.4 {
	@Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", at = @At("TAIL"))
	private void rda$fade(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		if (Screens.current() == null) rda$draw(new Gfx(graphics));
	}

	@Inject(method = "extractCrosshair", at = @At("HEAD"), cancellable = true)
	private void rda$crosshair(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		if (rogo.deathanimations.client.WorldPreview.hidesCrosshair()) ci.cancel();
	}

	@Inject(method = "extractChat", at = @At("HEAD"), cancellable = true)
	private void rda$chat(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		if (rogo.deathanimations.client.WorldPreview.hidesChat()) ci.cancel();
	}
	//?}
	//? if >=26.1 <26.4 {
	/*@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void rda$fade(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
		if (Screens.current() == null) rda$draw(new Gfx(graphics));
	}

	@Inject(method = "extractCrosshair", at = @At("HEAD"), cancellable = true)
	private void rda$crosshair(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
		if (rogo.deathanimations.client.WorldPreview.hidesCrosshair()) ci.cancel();
	}

	@Inject(method = "extractChat", at = @At("HEAD"), cancellable = true)
	private void rda$chat(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
		if (rogo.deathanimations.client.WorldPreview.hidesChat()) ci.cancel();
	}
	*///?}
	//? if <26.1 {
	/*@Inject(method = "render", at = @At("TAIL"))
	private void rda$fade(GuiGraphics graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
		if (Screens.current() == null) rda$draw(new Gfx(graphics));
	}

	@Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
	private void rda$crosshair(GuiGraphics graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
		if (rogo.deathanimations.client.WorldPreview.hidesCrosshair()) ci.cancel();
	}

	@Inject(method = "renderChat", at = @At("HEAD"), cancellable = true)
	private void rda$chat(GuiGraphics graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
		if (rogo.deathanimations.client.WorldPreview.hidesChat()) ci.cancel();
	}
	*///?}
	//? if <1.21.6 {
	/*/^ Before 1.21.6 hotbar items could show through the pretend death screen on the stage, so the hotbar hides then ^/
	@Inject(method = "renderItemHotbar", at = @At("HEAD"), cancellable = true)
	private void rda$hotbar(GuiGraphics graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
		if (rogo.deathanimations.client.WorldPreview.inPreviewDeath()) ci.cancel();
	}
	*///?}

	private static void rda$draw(Gfx g) {
		g.onTop(() -> { // in front of the hotbar (before 1.21.6 its items would show through)
			ScreenEffects.drawOverlay(g); // red edge / darkening
			var window = net.minecraft.client.Minecraft.getInstance().getWindow();
			int w = window.getGuiScaledWidth(), h = window.getGuiScaledHeight();
			rogo.deathanimations.client.PreviewDeathScreen.draw(g, w, h);   // the pretend death screen in the camera preview
			rogo.deathanimations.client.PreviewDeathScreen.drawEffectNote(g, w);
			ScreenFade.draw(g);          // the fade to black goes over everything
		});
	}
}
