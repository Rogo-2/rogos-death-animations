package rogo.deathanimations.mixin;

import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
//? if <26.3 {
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.gen.Invoker;
//?}

/** 1.21.11 only: lets us turn on a screen filter (26.x uses a list we add to instead, see LocalPlayerMixin). */
@Mixin(GameRenderer.class)
public interface GameRendererAccessor {
	//? if <26.3 {
	@Invoker("setPostEffect")
	void rda$setPostEffect(ResourceLocation id);
	//?}
}
