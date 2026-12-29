package rogo.deathanimations.client;

/** Whose death a style applies to. */
public enum Target {
	MY_KILLS("My kills", "Only affects players you kill."),
	OTHER_PLAYERS("Other deaths", "Only affects player deaths you didn't cause."),
	MY_DEATH("My own death", "Only affects your own death."),
	MOBS("Mobs", "Only affects mob deaths.");

	public final String label;
	/** one line shown at the top of the tab */
	public final String about;

	Target(String label, String about) {
		this.label = label;
		this.about = about;
	}
}
