package rogo.deathanimations.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import rogo.deathanimations.client.Gfx;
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
		if (Screens.current() == null) ScreenFade.draw(new Gfx(graphics));
	}
	//?} else {
	/*@Inject(method = "render", at = @At("TAIL"))
	private void rda$fade(GuiGraphics graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
		if (Screens.current() == null) ScreenFade.draw(new Gfx(graphics));
	}
	*///?}
}
