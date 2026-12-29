package rogo.deathanimations.client;

//? if <1.21.6 {
/*import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
*///?}

/** Before 1.21.6: draws a model from its render state with the right renderer (the GUI did this itself later). */
public final class EntityRenderers {
	private EntityRenderers() {
	}

	//? if <1.21.6 {
	/*@SuppressWarnings({"unchecked", "rawtypes"})
	public static void render(EntityRenderState state, PoseStack pose, MultiBufferSource buffers) {
		EntityRenderer renderer = rendererFor(state);
		if (renderer != null) renderer.render(state, pose, buffers, 15728880); // full bright
	}
	*///?}

	//? if >=1.21.5 <1.21.6 {
	/*private static EntityRenderer<?, ?> rendererFor(EntityRenderState state) {
		return Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(state);
	}
	*///?}

	//? if <1.21.5 {
	/*// render states don't know their entity type yet, so we remember it when we make one
	private static final java.util.Map<EntityRenderState, net.minecraft.world.entity.EntityType<?>> TYPES = new java.util.WeakHashMap<>();

	public static void tag(EntityRenderState state, net.minecraft.world.entity.EntityType<?> type) {
		TYPES.put(state, type);
	}

	private static EntityRenderer<?, ?> rendererFor(EntityRenderState state) {
		var maps = (rogo.deathanimations.mixin.EntityRenderDispatcherAccessor) Minecraft.getInstance().getEntityRenderDispatcher();
		if (state instanceof net.minecraft.client.renderer.entity.state.PlayerRenderState player)
			return maps.rda$playerRenderers().get(player.skin.model());
		return maps.rda$renderers().get(TYPES.get(state));
	}
	*///?}
}
