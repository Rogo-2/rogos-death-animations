package rogo.deathanimations.mixin;

import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
//? if <1.21.5 {
/*import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.entity.EntityType;
import org.spongepowered.asm.mixin.gen.Accessor;
import java.util.Map;
*///?}

/** 1.21.3 and 1.21.4 can't find a model's renderer from its render state, so we look it up ourselves. */
@Mixin(EntityRenderDispatcher.class)
public interface EntityRenderDispatcherAccessor {
	//? if <1.21.5 {
	/*@Accessor("renderers")
	Map<EntityType<?>, EntityRenderer<?, ?>> rda$renderers();

	@Accessor("playerRenderers")
	Map<PlayerSkin.Model, EntityRenderer<?, ?>> rda$playerRenderers();
	*///?}
}
