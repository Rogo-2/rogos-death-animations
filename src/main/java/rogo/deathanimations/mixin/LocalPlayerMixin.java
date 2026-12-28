package rogo.deathanimations.mixin;

import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import rogo.deathanimations.client.AutoRespawnMode;
import rogo.deathanimations.client.ModConfig;
import rogo.deathanimations.client.OwnDeath;
//? if >=26.3 {
/*import net.minecraft.resources.ResourceLocation;
import rogo.deathanimations.client.ScreenEffects;

import java.util.ArrayList;
import java.util.List;
*///?}

/**
 * Minecraft asks this right when you die: "show the death screen, or respawn instantly?"
 * We remember what the server wanted, and show our screen anyway so the animation can play.
 * Our screen then respawns you by itself if the server wanted instant respawn (Server default).
 */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
	/**
	 * Minecraft removes your own body exactly 1 second after you die, which froze it there: long effects
	 * (Launch, Fade away, a long Time) stopped halfway. With an effect longer than 1 second, the death
	 * timer keeps counting and the body stays; the mod hides it itself when the effect is done.
	 */
	@Inject(method = "tickDeath", at = @At("HEAD"), cancellable = true)
	private void rda$longerDeath(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		LocalPlayer self = (LocalPlayer) (Object) this;
		ModConfig.TargetSettings settings = rogo.deathanimations.client.DeathStyles.settingsFor(self);
		if (settings == null || settings.style.hidesBody || settings.durationTicks <= 20) return;
		if (self.deathTime < 32000) self.deathTime++;
		ci.cancel();
	}

	@Inject(method = "shouldShowDeathScreen", at = @At("RETURN"), cancellable = true)
	private void rda$alwaysShowDeath(CallbackInfoReturnable<Boolean> cir) {
		ModConfig config = ModConfig.get();
		if (!config.activeHere()) return;
		boolean serverShows = cir.getReturnValueZ();
		OwnDeath.rememberServerInstantRespawn(!serverShows);
		boolean ours = config.ownDeath.customScreen;
		if (ours || config.ownDeath.autoRespawnMode == AutoRespawnMode.OFF) cir.setReturnValue(true);
	}

	//? if >=26.3 {
	/*/^* 26.x: the screen filters come from this list every frame, so ours is added while you're dead. ^/
	@Inject(method = "getActivePostEffects", at = @At("RETURN"), cancellable = true)
	private void rda$addDeathFilter(CallbackInfoReturnable<List<ResourceLocation>> cir) {
		ResourceLocation filter = ScreenEffects.filter();
		if (filter == null) return;
		List<ResourceLocation> list = new ArrayList<>(cir.getReturnValue());
		list.add(filter);
		cir.setReturnValue(list);
	}
	*///?}
}
