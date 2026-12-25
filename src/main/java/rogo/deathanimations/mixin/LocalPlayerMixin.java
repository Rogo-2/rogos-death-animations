package rogo.deathanimations.mixin;

import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import rogo.deathanimations.client.AutoRespawnMode;
import rogo.deathanimations.client.ModConfig;
import rogo.deathanimations.client.OwnDeath;

/**
 * Minecraft asks this right when you die: "show the death screen, or respawn instantly?"
 * We remember what the server wanted, and show our screen anyway so the animation can play.
 * Our screen then respawns you by itself if the server wanted instant respawn (Server default).
 */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
	@Inject(method = "shouldShowDeathScreen", at = @At("RETURN"), cancellable = true)
	private void rda$alwaysShowDeath(CallbackInfoReturnable<Boolean> cir) {
		ModConfig config = ModConfig.get();
		if (!config.enabled) return;
		boolean serverShows = cir.getReturnValueZ();
		OwnDeath.rememberServerInstantRespawn(!serverShows);
		boolean ours = config.ownDeath.customScreen;
		if (ours || config.ownDeath.autoRespawnMode == AutoRespawnMode.OFF) cir.setReturnValue(true);
	}
}
