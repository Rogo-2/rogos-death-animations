package rogo.deathanimations.mixin;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import rogo.deathanimations.client.KillTracker;

/** Remembers what you hit and blow up, so we can tell which deaths are your kills. */
@Mixin(MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeMixin {
	@Inject(method = "attack", at = @At("HEAD"))
	private void rda$rememberAttack(Player player, Entity target, CallbackInfo ci) {
		KillTracker.onAttack(target);
	}

	@Inject(method = "useItemOn", at = @At("HEAD"))
	private void rda$rememberAnchor(LocalPlayer player, InteractionHand hand, BlockHitResult hit,
									CallbackInfoReturnable<InteractionResult> cir) {
		BlockPos pos = hit.getBlockPos();
		BlockState state = player.level().getBlockState(pos);
		if (!(state.getBlock() instanceof RespawnAnchorBlock)) return;
		int charge = state.getValue(RespawnAnchorBlock.CHARGE);
		// a charged anchor explodes when used with anything but glowstone (or when it's already full)
		boolean charging = player.getItemInHand(hand).is(Items.GLOWSTONE) && charge < RespawnAnchorBlock.MAX_CHARGES;
		if (charge > 0 && !charging) KillTracker.onAnchorUsed(pos);
	}
}
