package rogo.deathanimations.client;

public enum AutoRespawnMode {
	/** do what the server / world says (instant respawn if it's turned on there, otherwise the buttons) */
	SERVER_DEFAULT("Server default"),
	/** always: play the animation, fade to black and respawn by itself */
	ON("On"),
	/** never: always show the death screen with its buttons, even where respawn is normally instant */
	OFF("Off");

	public final String label;

	AutoRespawnMode(String label) {
		this.label = label;
	}
}
