package rogo.deathanimations.client;

/** Weather shown during a preview (only on your screen). */
public enum PreviewWeather {
	WORLD("Doesn't change", -1F, -1F),
	CLEAR("Clear", 0F, 0F),
	RAIN("Rain", 1F, 0F),
	THUNDER("Thunderstorm", 1F, 1F);

	public final String label;
	/** -1 = leave it alone */
	public final float rain, thunder;

	PreviewWeather(String label, float rain, float thunder) {
		this.label = label;
		this.rain = rain;
		this.thunder = thunder;
	}
}
