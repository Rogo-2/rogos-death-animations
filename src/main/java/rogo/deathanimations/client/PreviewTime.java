package rogo.deathanimations.client;

/** Time of day shown during a preview (only on your screen; Overworld only). */
public enum PreviewTime {
	WORLD("Doesn't change", -1),
	DAY("Day", 6000),
	SUNSET("Sunset", 12500),
	MIDNIGHT("Midnight", 18000);

	public final String label;
	/** time of the day in ticks (0-23999), -1 = leave it alone */
	public final long ticks;

	PreviewTime(String label, long ticks) {
		this.label = label;
		this.ticks = ticks;
	}
}
