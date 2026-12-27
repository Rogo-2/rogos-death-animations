package rogo.deathanimations.client;

import java.util.Random;

/** Picks particle colours from a target's colour settings. */
public final class EffectColor {
	private EffectColor() {
	}

	/** The colour for one particle (0xRRGGBB). */
	public static int pick(ModConfig.TargetSettings settings, Random random) {
		return switch (settings.colorMode) {
			case CUSTOM -> settings.color & 0xFFFFFF;
			case RAINBOW -> hsvToRgb(random.nextFloat(), 0.85F, 1F);
			case AUTO -> switch (settings.style) {
				case CRYSTAL_SHATTER -> random.nextBoolean() ? 0xB040FF : 0xFF60D0;
				case LAUNCH -> random.nextBoolean() ? 0xFFD02A : 0xFF8A1E;
				default -> new int[]{0xFF7A1A, 0xFFC43A, 0x8A1A10}[random.nextInt(3)]; // Explode: fire orange, yellow, dark red
			};
		};
	}

	/** hue, saturation, value from 0 to 1 -> 0xRRGGBB */
	/** Mixes a colour towards white. amount 0 = same colour, 1 = white. */
	public static int lighten(int rgb, float amount) {
		int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
		r += Math.round((255 - r) * amount);
		g += Math.round((255 - g) * amount);
		b += Math.round((255 - b) * amount);
		return (r << 16) | (g << 8) | b;
	}

	public static int hsvToRgb(float hue, float saturation, float value) {
		float h = (hue - (float) Math.floor(hue)) * 6F;
		int sector = (int) h;
		float f = h - sector;
		float p = value * (1F - saturation);
		float q = value * (1F - f * saturation);
		float t = value * (1F - (1F - f) * saturation);
		float r, g, b;
		switch (sector) {
			case 0 -> { r = value; g = t; b = p; }
			case 1 -> { r = q; g = value; b = p; }
			case 2 -> { r = p; g = value; b = t; }
			case 3 -> { r = p; g = q; b = value; }
			case 4 -> { r = t; g = p; b = value; }
			default -> { r = value; g = p; b = q; }
		}
		return ((int) (r * 255F + 0.5F) << 16) | ((int) (g * 255F + 0.5F) << 8) | (int) (b * 255F + 0.5F);
	}

	/** 0xRRGGBB -> {hue, saturation, value}, each 0 to 1 */
	public static float[] rgbToHsv(int rgb) {
		float r = ((rgb >> 16) & 0xFF) / 255F, g = ((rgb >> 8) & 0xFF) / 255F, b = (rgb & 0xFF) / 255F;
		float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
		float delta = max - min;
		float hue;
		if (delta == 0) hue = 0;
		else if (max == r) hue = ((g - b) / delta) / 6F;
		else if (max == g) hue = ((b - r) / delta + 2F) / 6F;
		else hue = ((r - g) / delta + 4F) / 6F;
		if (hue < 0) hue += 1F;
		return new float[]{hue, max == 0 ? 0 : delta / max, max};
	}
}
