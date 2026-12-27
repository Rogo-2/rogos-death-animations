package rogo.deathanimations.client;

public enum SoundMode {
	/** the style's own sounds, plus the game's normal death sound */
	DEFAULT("Style's sound"),
	/** only the game's normal death sound, nothing extra */
	VANILLA("Vanilla"),
	/** your chosen sound, plus the game's normal death sound */
	CUSTOM("Custom"),
	/** nothing at all, even the game's death sound is muted */
	OFF("Off");

	public final String label;

	SoundMode(String label) {
		this.label = label;
	}
}
