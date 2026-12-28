package rogo.deathanimations.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import rogo.deathanimations.client.Corpses;
//? if >=26.2 {
/*import net.minecraft.client.renderer.extract.LevelExtractor;
*///?} else {
import net.minecraft.client.renderer.LevelRenderer;
//?}

/**
 * Minecraft only draws an entity if the spot it really stands on is on screen. A launched body is drawn
 * high above that spot, so when the death camera looked up at it, the ground spot left the screen and
 * the body vanished (in real games; the stage is above the world, where this check is skipped).
 * For bodies drawn somewhere else, we hand Minecraft a spot above the world, so the check is skipped too.
 */
//? if >=26.2 {
/*@Mixin(LevelExtractor.class)
*///?} else {
@Mixin(LevelRenderer.class)
//?}
public abstract class EntityCullMixin {
	//? if >=26.2 {
	/*@Redirect(method = "isEntityVisible", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;blockPosition()Lnet/minecraft/core/BlockPos;"))
	*///?}
	//? if >=1.21.9 <26.2 {
	/*@Redirect(method = "extractVisibleEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;blockPosition()Lnet/minecraft/core/BlockPos;"))
	*///?}
	//? if <1.21.9 {
	@Redirect(method = "collectVisibleEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;blockPosition()Lnet/minecraft/core/BlockPos;"))
	//?}
	private BlockPos rda$drawnElsewhere(Entity entity) {
		BlockPos pos = entity.blockPosition();
		if (Corpses.drawnElsewhere(entity)) return new BlockPos(pos.getX(), entity.level().getMaxY() + 64, pos.getZ());
		return pos;
	}
}
