package rogo.deathanimations.client;

/** How a death looks. */
public enum DeathStyle {
	VANILLA("Vanilla", false, false, true),
	NONE("None", true, false, false),
	FREEZE("Freeze", false, true, true),
	FADE("Fade out", false, true, false),
	EXPLODE("Explode", true, false, false),
	LAUNCH("Launch", false, true, false),
	LIGHTNING("Lightning", false, false, true),
	CRYSTAL_SHATTER("Crystal Shatter", true, false, false),
	TOTEM_BURST("Totem Burst", false, false, true);

	public final String label;
	/** the body disappears the moment the death starts */
	public final boolean hidesBody;
	/** the body stays upright (no falling-over tilt) */
	public final boolean upright;
	/** the white poof cloud plays when the duration ends */
	public final boolean poofAtEnd;

	DeathStyle(String label, boolean hidesBody, boolean upright, boolean poofAtEnd) {
		this.label = label;
		this.hidesBody = hidesBody;
		this.upright = upright;
		this.poofAtEnd = poofAtEnd;
	}
}
