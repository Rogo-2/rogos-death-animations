package rogo.deathanimations.client;

/** Colour of the particles for Explode and Crystal Shatter. */
public enum EffectColor {
	AUTO("Auto", -1),
	RED("Red", 0xD01818),
	ORANGE("Orange", 0xFF8A1E),
	GOLD("Gold", 0xFFD02A),
	GREEN("Green", 0x3CE046),
	AQUA("Aqua", 0x3CE6E6),
	BLUE("Blue", 0x3C64FF),
	PURPLE("Purple", 0xA03CFF),
	PINK("Pink", 0xFF5AC8),
	WHITE("White", 0xF0F0F0),
	RAINBOW("Rainbow", -1);

	public final String label;
	private final int rgb;

	EffectColor(String label, int rgb) {
		this.label = label;
		this.rgb = rgb;
	}

	/** The colour for one particle. Auto uses each style's own colour, Rainbow picks a new one every time. */
	public int pick(DeathStyle style, java.util.Random random) {
		if (this == RAINBOW) return java.awt.Color.HSBtoRGB(random.nextFloat(), 0.85F, 1F) & 0xFFFFFF;
		if (this == AUTO) {
			if (style == DeathStyle.CRYSTAL_SHATTER) return random.nextBoolean() ? 0xB040FF : 0xFF60D0;
			return random.nextBoolean() ? 0xB01010 : 0x701010; // Explode: dark red bits
		}
		return rgb;
	}
}
