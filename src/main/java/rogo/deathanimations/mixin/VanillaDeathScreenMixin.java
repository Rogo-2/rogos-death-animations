package rogo.deathanimations.mixin;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.DeathScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import rogo.deathanimations.client.ModConfig;

/**
 * Minecraft's own death screen turns its buttons on after 1 second. With the Vanilla death screen and your
 * own time, we count ourselves instead: the buttons stay hidden, then appear (ready to click) at your time.
 */
@Mixin(DeathScreen.class)
public abstract class VanillaDeathScreenMixin {
	@Unique
	private int rda$ticks = 0;

	@Unique
	private static boolean rda$customTime() {
		ModConfig config = ModConfig.get();
		return config.activeHere() && !config.ownDeath.customScreen && config.ownDeath.vanillaButtonDelayTicks != 20;
	}

	@Inject(method = "init", at = @At("TAIL"))
	private void rda$init(CallbackInfo ci) {
		if (rda$customTime()) rda$update();
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void rda$tick(CallbackInfo ci) {
		if (!rda$customTime()) return;
		rda$ticks++;
		rda$update();
	}

	@Unique
	private void rda$update() {
		DeathScreenAccessor screen = (DeathScreenAccessor) this;
		screen.rda$setDelayTicker(100); // keeps Minecraft's own 1-second switch out of the way
		boolean on = rda$ticks >= ModConfig.get().ownDeath.vanillaButtonDelayTicks;
		for (Button button : screen.rda$getExitButtons()) {
			button.active = on;
			//? if >=26.4 {
			/*button.setVisible(on);
			*///?} else {
			button.visible = on;
			//?}
		}
	}
}
