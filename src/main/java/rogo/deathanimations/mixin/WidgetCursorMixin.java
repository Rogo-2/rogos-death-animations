package rogo.deathanimations.mixin;

import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import rogo.deathanimations.client.SettingsScreen;

/** A setting behind an open dropdown doesn't change the mouse cursor (like the "can't use" cursor of a greyed slider). */
@Mixin({AbstractWidget.class, AbstractSliderButton.class}) // sliders have their own cursor code in 26.x
public abstract class WidgetCursorMixin {
	@Inject(method = "handleCursor", at = @At("HEAD"), cancellable = true, require = 0)
	private void rda$behindDropdown(CallbackInfo ci) {
		if (SettingsScreen.coveredByDropdown((AbstractWidget) (Object) this)) ci.cancel();
	}
}
