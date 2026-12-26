package rogo.deathanimations.client;

/** Where the camera watches the in-world preview from. */
public enum PreviewAngle {
	FRONT("Front"),
	SIDE("Side"),
	ABOVE("Above"),
	CIRCLE("Circle");

	public final String label;

	PreviewAngle(String label) {
		this.label = label;
	}
}
