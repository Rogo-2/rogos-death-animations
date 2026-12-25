package rogo.deathanimations.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import rogo.deathanimations.client.Corpses;
import rogo.deathanimations.client.DeathStyles;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
	/** The vanilla poof plays when the server removes the body. We play it ourselves when the duration ends. */
	@Inject(method = "makePoofParticles", at = @At("HEAD"), cancellable = true)
	private void rda$ownPoofTiming(CallbackInfo ci) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (!self.level().isClientSide() || Corpses.isBypassing()) return;
		if (DeathStyles.settingsFor(self) != null) ci.cancel();
	}

	/** Fair play: bodies we keep around (or have hidden) can't be targeted, so they never block your hits. */
	@Inject(method = "isPickable", at = @At("HEAD"), cancellable = true)
	private void rda$notTargetable(CallbackInfoReturnable<Boolean> cir) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (!self.level().isClientSide()) return;
		if (Corpses.isKept(self) || (DeathStyles.isDying(self) && Corpses.isFinished(self))) {
			cir.setReturnValue(false);
		}
	}
}
