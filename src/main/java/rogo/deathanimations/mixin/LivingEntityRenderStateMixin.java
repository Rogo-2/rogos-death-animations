package rogo.deathanimations.mixin;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import rogo.deathanimations.client.DeathRenderState;
import rogo.deathanimations.client.DeathStyle;

/** Gives every living entity's render state room for our death style and progress. */
@Mixin(LivingEntityRenderState.class)
public class LivingEntityRenderStateMixin implements DeathRenderState {
	@Unique
	private DeathStyle rda$style = DeathStyle.VANILLA;
	@Unique
	private float rda$progress = 0F;
	@Unique
	private final double[] rda$offset = new double[3];

	@Override
	public DeathStyle rda$getStyle() {
		return rda$style;
	}

	@Override
	public void rda$setStyle(DeathStyle style) {
		this.rda$style = style;
	}

	@Override
	public float rda$getProgress() {
		return rda$progress;
	}

	@Override
	public void rda$setProgress(float progress) {
		this.rda$progress = progress;
	}

	@Override
	public double[] rda$getOffset() {
		return rda$offset;
	}

	@Override
	public void rda$setOffset(double x, double y, double z) {
		rda$offset[0] = x;
		rda$offset[1] = y;
		rda$offset[2] = z;
	}
}
