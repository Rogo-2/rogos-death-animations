package rogo.deathanimations.client;

/** Extra info we attach to Minecraft's render state of a living entity. */
public interface DeathRenderState {
	DeathStyle rda$getStyle();

	void rda$setStyle(DeathStyle style);

	/** 0 when the death starts, 1 when the body is about to disappear. */
	float rda$getProgress();

	void rda$setProgress(float progress);

	/**
	 * How far the body is drawn away from where the entity really is (Launch, Stop in place).
	 * Only used before 1.21.9: newer versions draw the body where the render state says.
	 */
	double[] rda$getOffset();

	void rda$setOffset(double x, double y, double z);
}
