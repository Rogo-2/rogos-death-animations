package rogo.deathanimations.client;

/** Whose death a style applies to. */
public enum Target {
	MY_KILLS("My kills"),
	OTHER_PLAYERS("Other players"),
	MY_DEATH("My own death"),
	MOBS("Mobs");

	public final String label;

	Target(String label) {
		this.label = label;
	}
}
