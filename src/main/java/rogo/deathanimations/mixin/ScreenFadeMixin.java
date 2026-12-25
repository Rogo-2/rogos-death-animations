package rogo.deathanimations.mixin;

import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import rogo.deathanimations.client.Gfx;
import rogo.deathanimations.client.ScreenFade;
//? if >=26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?} else {
/*import net.minecraft.client.gui.GuiGraphics;
*///?}

/** The fade to black goes over every screen too (like the "loading terrain" screen when you respawn). */
@Mixin(Screen.class)
public abstract class ScreenFadeMixin {
	//? if >=26.1 {
	@Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("TAIL"))
	private void rda$fade(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		ScreenFade.draw(new Gfx(graphics));
	}
	//?} else {
	/*@Inject(method = "renderWithTooltipAndSubtitles", at = @At("TAIL"))
	private void rda$fade(GuiGraphics graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		ScreenFade.draw(new Gfx(graphics));
	}
	*///?}
}
