package rogo.deathanimations.client;

/** Extra info we attach to Minecraft's render state of a living entity. */
public interface DeathRenderState {
	DeathStyle rda$getStyle();

	void rda$setStyle(DeathStyle style);

	/** 0 when the death starts, 1 when the body is about to disappear. */
	float rda$getProgress();

	void rda$setProgress(float progress);
}
