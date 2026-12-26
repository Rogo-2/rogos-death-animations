package rogo.deathanimations.mixin;

import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import rogo.deathanimations.client.AutoRespawnMode;
import rogo.deathanimations.client.ModConfig;
import rogo.deathanimations.client.OwnDeath;
//? if >=26.1 {
import net.minecraft.resources.Identifier;
import rogo.deathanimations.client.ScreenEffects;

import java.util.ArrayList;
import java.util.List;
//?}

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
		if (!config.activeHere()) return;
		boolean serverShows = cir.getReturnValueZ();
		OwnDeath.rememberServerInstantRespawn(!serverShows);
		boolean ours = config.ownDeath.customScreen;
		if (ours || config.ownDeath.autoRespawnMode == AutoRespawnMode.OFF) cir.setReturnValue(true);
	}

	//? if >=26.1 {
	/** 26.x: the screen filters come from this list every frame, so ours is added while you're dead. */
	@Inject(method = "getActivePostEffects", at = @At("RETURN"), cancellable = true)
	private void rda$addDeathFilter(CallbackInfoReturnable<List<Identifier>> cir) {
		Identifier filter = ScreenEffects.filter();
		if (filter == null) return;
		List<Identifier> list = new ArrayList<>(cir.getReturnValue());
		list.add(filter);
		cir.setReturnValue(list);
	}
	//?}
}
