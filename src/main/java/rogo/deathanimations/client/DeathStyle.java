package rogo.deathanimations.client;

/** How a death looks. */
public enum DeathStyle {
	//            label            hidesBody upright poofAtEnd particles colour sound
	VANILLA("Vanilla", false, false, true, false, false, false),
	NONE("None", true, false, false, false, false, false),
	FREEZE("Freeze", false, true, true, false, false, false),
	FADE("Fade out", false, true, false, false, false, false),
	EXPLODE("Explode", true, false, false, true, true, true),
	LAUNCH("Launch", false, true, false, true, true, true),
	LIGHTNING("Lightning", false, false, true, false, false, false),
	CRYSTAL_SHATTER("Crystal Shatter", true, false, false, true, true, true),
	TOTEM_BURST("Totem Burst", false, false, true, true, false, true);

	public final String label;
	/** the body disappears the moment the death starts */
	public final boolean hidesBody;
	/** the body stays upright (no falling-over tilt) */
	public final boolean upright;
	/** the white poof cloud plays when the duration ends */
	public final boolean poofAtEnd;
	/** has particles, so amount, speed and size settings matter */
	public final boolean hasParticles;
	/** uses the colour setting */
	public final boolean usesColor;
	/** has its own sounds, so the volume setting matters */
	public final boolean hasSound;

	DeathStyle(String label, boolean hidesBody, boolean upright, boolean poofAtEnd,
			   boolean hasParticles, boolean usesColor, boolean hasSound) {
		this.label = label;
		this.hidesBody = hidesBody;
		this.upright = upright;
		this.poofAtEnd = poofAtEnd;
		this.hasParticles = hasParticles;
		this.usesColor = usesColor;
		this.hasSound = hasSound;
	}
}
