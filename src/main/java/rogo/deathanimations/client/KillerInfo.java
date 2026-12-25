package rogo.deathanimations.client;

/** What to show about whoever killed you. */
public enum KillerInfo {
	OFF("Off"),
	NAME("Name"),
	NAME_AND_HEAD("Name + head");

	public final String label;

	KillerInfo(String label) {
		this.label = label;
	}
}
