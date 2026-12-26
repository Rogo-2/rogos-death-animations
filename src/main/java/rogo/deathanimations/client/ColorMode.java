package rogo.deathanimations.client;

public enum ColorMode {
	AUTO("Default"),
	CUSTOM("Custom"),
	RAINBOW("Rainbow");

	public final String label;

	ColorMode(String label) {
		this.label = label;
	}
}
