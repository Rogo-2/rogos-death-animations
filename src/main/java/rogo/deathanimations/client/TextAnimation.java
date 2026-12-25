package rogo.deathanimations.client;

/** How the big death text appears. */
public enum TextAnimation {
	FADE("Fade in"),
	POP("Pop"),
	SLAM("Slam"),
	TYPE("Typewriter");

	public final String label;

	TextAnimation(String label) {
		this.label = label;
	}
}
