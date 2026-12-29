package rogo.deathanimations.mixin;

import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import rogo.deathanimations.client.Gfx;
import rogo.deathanimations.client.OwnDeathScreen;
import rogo.deathanimations.client.ScreenEffects;
import rogo.deathanimations.client.ScreenFade;
//? if >=26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?} else {
/*import net.minecraft.client.gui.GuiGraphics;
*///?}

/** The fade to black goes over every screen too (like the "loading terrain" screen when you respawn). */
@Mixin(Screen.class)
public abstract class ScreenFadeMixin {
	//? if >=26.4 {
	@Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("TAIL"))
	private void rda$fade(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		rda$draw(new Gfx(graphics));
	}
	//?}
	//? if >=26.1 <26.4 {
	/*@Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("TAIL"))
	private void rda$fade(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		rda$draw(new Gfx(graphics));
	}
	*///?}
	//? if >=1.21.9 <26.1 {
	/*@Inject(method = "renderWithTooltipAndSubtitles", at = @At("TAIL"))
	private void rda$fade(GuiGraphics graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		rda$draw(new Gfx(graphics));
	}
	*///?}
	//? if <1.21.9 {
	/*@Inject(method = "renderWithTooltip", at = @At("TAIL"))
	private void rda$fadeOld(GuiGraphics graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		rda$draw(new Gfx(graphics));
	}
	*///?}

	private void rda$draw(Gfx g) {
		// our death screen draws the red edge / darkening under its buttons itself
		// (other screens, like the quit question, get the red edge / dimming but never the big text over their own words)
		if (!((Object) this instanceof OwnDeathScreen)) ScreenEffects.drawOverlay(g, false);
		ScreenFade.draw(g);
	}
}
