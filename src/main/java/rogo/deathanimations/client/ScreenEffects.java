package rogo.deathanimations.client;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
//? if <26.3 {
/*import rogo.deathanimations.mixin.GameRendererAccessor;
*///?}

/**
 * Screen effects while you're dead: black and white, blur (real Minecraft screen filters),
 * a red edge and a slow darkening (drawn over the screen).
 */
public final class ScreenEffects {
	// which filter files to use: Minecraft changed their format a few times
	//? if >=26.4 {
	private static final String VERSION_TAG = "v26";
	//?}
	//? if >=1.21.9 <26.4 {
	/*private static final String VERSION_TAG = "v121";
	*///?}
	//? if >=1.21.6 <1.21.9 {
	/*private static final String VERSION_TAG = "v1216";
	*///?}
	//? if >=1.21.5 <1.21.6 {
	/*private static final String VERSION_TAG = "v1215";
	*///?}
	//? if <1.21.5 {
	/*private static final String VERSION_TAG = "v1213";
	*///?}

	private static long startNanos;
	private static boolean wasActive = false;

	private ScreenEffects() {
	}

	/** The settings in use: the unsaved ones during a preview, the saved ones otherwise. Null when no effect should show. */
	private static ModConfig.OwnDeathSettings active() {
		if (!ModConfig.get().activeHere()) return null;
		if (WorldPreview.inPreviewDeath()) return WorldPreview.previewCameraSettings();
		if (DeathCamera.sameDeath()) return ModConfig.get().ownDeath;
		return null;
	}

	private static double seconds() {
		return (System.nanoTime() - startNanos) / 1_000_000_000.0;
	}

	/** The screen filter to use right now, or null. */
	public static Identifier filter() {
		ModConfig.OwnDeathSettings s = active();
		if (s == null) return null;
		int gray = s.grayPercent / 25 * 25, blur = s.blurPercent / 25 * 25;
		if (gray == 0 && blur == 0) return null;
		// one ready-made filter file per strength step (Minecraft's filters can't change strength by themselves)
		return Identifier.fromNamespaceAndPath("rogos-death-animations", "gray" + gray + "_blur" + blur + "_" + VERSION_TAG);
	}

	/** Every tick: notice when an effect starts (for fading in), and switch the filter on old versions. */
	public static void tick() {
		boolean isActive = active() != null;
		if (isActive && !wasActive) startNanos = System.nanoTime();
		wasActive = isActive;

		//? if <26.3 {
		/*// 1.21.11 has one filter slot: set ours, or clear it when it's ours and not needed anymore
		Minecraft mc = Minecraft.getInstance();
		Identifier want = filter();
		Identifier current = mc.gameRenderer.currentPostEffect();
		if (want != null && !want.equals(current)) {
			((GameRendererAccessor) mc.gameRenderer).rda$setPostEffect(want);
		} else if (want == null && current != null && current.getNamespace().equals("rogos-death-animations")) {
			mc.gameRenderer.clearPostEffect();
		}
		*///?}
	}

	/** Red edge, dimming and the big text, drawn over the game (and over our death screen). */
	public static void drawOverlay(Gfx g) {
		drawOverlay(g, true);
	}

	/** text = false: only the red edge and dimming (over other screens, like "Are you sure you want to quit?"). */
	public static void drawOverlay(Gfx g, boolean text) {
		ModConfig.OwnDeathSettings s = active();
		if (s == null) return;
		Minecraft mc = Minecraft.getInstance();
		int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
		// the death's own clock, so nothing can show "too early" for a frame (that was the text flash)
		double t = DeathCamera.secondsSinceStart();

		if (s.darkenPercent > 0) {
			// slowly gets darker over the time before the buttons / respawn (100% = 85% black)
			double time = Math.max(1.0, s.buttonDelayTicks / 20.0);
			int a = (int) (Math.min(1.0, t / time) * 0.85 * s.darkenPercent / 100.0 * 255);
			g.fill(0, 0, w, h, a << 24);
		}
		if (s.redEdgePercent > 0) {
			float strength = (float) Math.min(1.0, t / 0.6);
			int thickness = Math.max(20, (int) (Math.min(w, h) / 5 * (0.5 + s.redEdgePercent / 100.0)));
			int red = 0xB00000;
			int maxA = (int) (strength * 200 * s.redEdgePercent / 100.0);
			g.gradient(0, 0, w, thickness, (maxA << 24) | red, red);
			g.gradient(0, h - thickness, w, h, red, (maxA << 24) | red);
			for (int i = 0; i < thickness; i += 2) {
				double f = 1.0 - (double) i / thickness;
				int a = (int) (maxA * f * f);
				g.fill(i, 0, i + 2, h, (a << 24) | red);
				g.fill(w - i - 2, 0, w - i, h, (a << 24) | red);
			}
		}
		if (text && s.customScreen) DeathText.draw(g, s, t, w, h); // Minecraft's own death screen stays 100% vanilla
	}
}
