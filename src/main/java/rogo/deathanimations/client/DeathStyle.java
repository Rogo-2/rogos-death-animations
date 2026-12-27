package rogo.deathanimations.client;

/** How a death looks. */
public enum DeathStyle {
	//            label            hidesBody upright poofAtEnd particles colour sound
	VANILLA("Vanilla", false, false, true, false, false, false),
	NONE("None", true, false, false, false, false, false),
	FREEZE("Freeze", false, true, true, false, false, true),
	FADE("Fade away", false, true, false, false, false, true),
	EXPLODE("Explode", true, false, false, true, true, true),
	LAUNCH("Launch", false, true, false, true, true, true),
	LIGHTNING("Lightning", false, false, true, false, false, true),
	CRYSTAL_SHATTER("Crystal Shatter", true, false, false, true, true, true),
	TOTEM_BURST("Totem Burst", false, false, true, true, true, true);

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

	/** One line for the hover box. */
	public String description() {
		return switch (this) {
			case VANILLA -> "Minecraft's normal death: falls over, then a white poof.";
			case NONE -> "Gone instantly: no falling over, no poof.";
			case FREEZE -> "The body freezes up, then cracks like ice and poofs.";
			case FADE -> "The body stays upright and fades away.";
			case EXPLODE -> "A blast: a bang, smoke going up and fiery bits flying out.";
			case LAUNCH -> "The body shoots up into the sky with a firework.";
			case LIGHTNING -> "Lightning strikes the body (only on your screen).";
			case CRYSTAL_SHATTER -> "The body breaks like glass: shards fly out and fall, in your colour.";
			case TOTEM_BURST -> "A totem pop: the sound and the particles (in your colour if you pick one).";
		};
	}
}
