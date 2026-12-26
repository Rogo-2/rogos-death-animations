package rogo.deathanimations.mixin;

import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import rogo.deathanimations.client.WorldPreview;
import rogo.deathanimations.client.OwnDeath;
//? if >=26.1 {
import net.minecraft.client.gui.Gui;
//?} else {
/*import net.minecraft.client.Minecraft;
*///?}

/** When Minecraft opens its death screen, ours opens instead (if turned on). */
//? if >=26.1 {
@Mixin(Gui.class)
//?} else {
/*@Mixin(Minecraft.class)
*///?}
public abstract class ScreenSwapMixin {
	// during a preview, Esc doesn't flash the pause menu: the preview fades out instead
	@Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
	private void rda$blockDuringPreview(Screen screen, CallbackInfo ci) {
		if (WorldPreview.blocksScreen(screen)) ci.cancel();
	}

	@ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
	private Screen rda$swapDeathScreen(Screen screen) {
		return OwnDeath.replaceScreen(screen);
	}
}
