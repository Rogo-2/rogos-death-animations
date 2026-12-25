package rogo.deathanimations.client;

import net.minecraft.client.Minecraft;

/** A full-screen fade to black and back, for a smooth auto respawn. */
public final class ScreenFade {
	private enum State { NONE, OUT, BLACK, IN }

	private static State state = State.NONE;
	private static long startNanos;
	private static double seconds;
	private static int blackTicks;

	private ScreenFade() {
	}

	public static void fadeOut(int ticks) {
		state = State.OUT;
		startNanos = System.nanoTime();
		seconds = Math.max(1, ticks) / 20.0;
	}

	/** Stays black until fadeIn (with a safety limit, so it can never stay black forever). */
	public static void holdBlack() {
		state = State.BLACK;
		blackTicks = 0;
	}

	public static void fadeIn(int ticks) {
		state = State.IN;
		startNanos = System.nanoTime();
		seconds = Math.max(1, ticks) / 20.0;
	}

	public static void clear() {
		state = State.NONE;
	}

	public static boolean isBlack() {
		return state == State.BLACK;
	}

	public static void tick() {
		if (state == State.BLACK && ++blackTicks > 100) fadeIn(10);
	}

	/** 0 = nothing, 1 = fully black */
	public static float alpha() {
		double t = (System.nanoTime() - startNanos) / 1_000_000_000.0 / seconds;
		return switch (state) {
			case NONE -> 0F;
			case BLACK -> 1F;
			case OUT -> {
				if (t >= 1) {
					state = State.BLACK;
					blackTicks = 0;
					yield 1F;
				}
				yield (float) t;
			}
			case IN -> {
				if (t >= 1) {
					state = State.NONE;
					yield 0F;
				}
				yield (float) (1 - t);
			}
		};
	}

	public static void draw(Gfx g) {
		float a = alpha();
		if (a <= 0F) return;
		Minecraft mc = Minecraft.getInstance();
		int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
		g.fill(0, 0, w, h, ((int) (a * 255) << 24));
	}
}
