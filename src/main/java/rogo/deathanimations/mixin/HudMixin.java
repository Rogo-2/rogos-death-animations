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
import net.minecraft.client.gui.Hud;
//?} else {
/*import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
*///?}

/** Draws the fade to black over the game (when no screen is open; screens draw it themselves). */
//? if >=26.1 {
@Mixin(Hud.class)
//?} else {
/*@Mixin(Gui.class)
*///?}
public abstract class HudMixin {
	//? if >=26.1 {
	@Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", at = @At("TAIL"))
	private void rda$fade(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		if (Screens.current() == null) rda$draw(new Gfx(graphics));
	}
	//?} else {
	/*@Inject(method = "render", at = @At("TAIL"))
	private void rda$fade(GuiGraphics graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
		if (Screens.current() == null) rda$draw(new Gfx(graphics));
	}
	*///?}

	// no crosshair in the middle of the shot while a preview plays
	//? if >=26.1 {
	@Inject(method = "extractCrosshair", at = @At("HEAD"), cancellable = true)
	private void rda$crosshair(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		if (rogo.deathanimations.client.WorldPreview.hidesCrosshair()) ci.cancel();
	}

	// no chat over the shot while a preview plays
	@Inject(method = "extractChat", at = @At("HEAD"), cancellable = true)
	private void rda$chat(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		if (rogo.deathanimations.client.WorldPreview.hidesChat()) ci.cancel();
	}
	//?} else {
	/*@Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
	private void rda$crosshair(GuiGraphics graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
		if (rogo.deathanimations.client.WorldPreview.hidesCrosshair()) ci.cancel();
	}

	@Inject(method = "renderChat", at = @At("HEAD"), cancellable = true)
	private void rda$chat(GuiGraphics graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
		if (rogo.deathanimations.client.WorldPreview.hidesChat()) ci.cancel();
	}
	*///?}

	private static void rda$draw(Gfx g) {
		ScreenEffects.drawOverlay(g); // red edge / darkening
		var window = net.minecraft.client.Minecraft.getInstance().getWindow();
		int w = window.getGuiScaledWidth(), h = window.getGuiScaledHeight();
		rogo.deathanimations.client.PreviewDeathScreen.draw(g, w, h);   // the pretend death screen in the camera preview
		rogo.deathanimations.client.PreviewDeathScreen.drawEffectNote(g, w);
		ScreenFade.draw(g);          // the fade to black goes over everything
	}
}
