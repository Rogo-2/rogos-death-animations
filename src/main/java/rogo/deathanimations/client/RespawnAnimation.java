package rogo.deathanimations.client;

/** How the camera comes back into your eyes after you respawn. */
public enum RespawnAnimation {
	OFF("Off"),
	FLY_DOWN("Fly down"),
	ZOOM_IN("Zoom in"),
	SPIRAL_IN("Spiral in");

	public final String label;

	RespawnAnimation(String label) {
		this.label = label;
	}
}
