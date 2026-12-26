package rogo.deathanimations.client;

/** Where the mod does anything at all. */
public enum ShowIn {
	BOTH("Everywhere"),
	SINGLEPLAYER("Singleplayer"),
	MULTIPLAYER("Multiplayer");

	public final String label;

	ShowIn(String label) {
		this.label = label;
	}
}
