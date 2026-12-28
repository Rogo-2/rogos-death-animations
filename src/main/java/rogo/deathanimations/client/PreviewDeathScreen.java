package rogo.deathanimations.client;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * During "Preview on stage" of your own death: a pretend death screen drawn over the game (a real screen
 * would stop the preview). It shows the screen you picked, its buttons come at your time, and just before
 * the respawn the Respawn button lights up like it was clicked.
 */
public final class PreviewDeathScreen {
	private static final ResourceLocation BUTTON = ResourceLocation.withDefaultNamespace("widget/button");
	private static final ResourceLocation BUTTON_HOVER = ResourceLocation.withDefaultNamespace("widget/button_highlighted");
	private static final ResourceLocation BUTTON_OFF = ResourceLocation.withDefaultNamespace("widget/button_disabled");
	/** how long the buttons stay before Respawn gets "clicked" */
	public static final int SHOW_TICKS = 15;
	private static final int CLICK_TICKS = 6;

	private PreviewDeathScreen() {
	}

	public static void draw(Gfx g, int w, int h) {
		ModConfig.OwnDeathSettings o = WorldPreview.previewCameraSettings();
		if (o == null || !WorldPreview.inPreviewDeath()) return;
		if (WorldPreview.previewAutoRespawn()) return; // auto respawn: no buttons, it fades
		Minecraft mc = Minecraft.getInstance();
		var font = mc.font;
		int since = WorldPreview.ticksSinceDeath(), until = WorldPreview.ticksUntilRespawn();
		boolean clicking = until <= CLICK_TICKS;
		String name = mc.player == null ? "You" : mc.player.getName().getString();
		int score = mc.player == null ? 0 : mc.player.getScore();

		if (!o.customScreen) {
			// Minecraft's own death screen: red over everything, the title, and the two buttons
			g.gradient(0, 0, w, h, 0x60500000, 0xA0803030);
			g.scaledCenteredText(font, Component.literal("You Died!"), w / 2F, 30, 2F, 0xFFFFFFFF);
			g.centeredText(font, Component.literal(name + " died"), w / 2, 85, 0xFFFFFFFF);
			g.centeredText(font, Component.literal("Score: " + score), w / 2, 100, 0xFFFFFF55);
			boolean on = since >= o.vanillaButtonDelayTicks;
			if (o.vanillaButtonDelayTicks == 20 || on) { // with your own time they're hidden until then
				int bx = w / 2 - 100, by = h / 4 + 72;
				button(g, bx, by, 200, "Respawn", on, clicking);
				button(g, bx, by + 24, 200, "Title Screen", on, false);
			}
			return;
		}
		// the Cinematic screen: nothing in the way, then the buttons at the bottom
		if (since < WorldPreview.cinematicButtonTicks()) return; // never before the death effect is done
		g.gradient(0, h - 90, w, h, 0x00000000, 0xB0000000);
		g.centeredText(font, Component.literal(name + " died"), w / 2, h - 66, 0xFFFFFFFF);
		g.centeredText(font, Component.literal("Score: " + score), w / 2, h - 52, 0xFFFFFF55);
		int bw = 150, by = h - 34;
		button(g, w / 2 - bw - 3, by, bw, "Respawn", true, clicking);
		button(g, w / 2 + 3, by, bw, "Title screen", true, false);
	}

	private static void button(Gfx g, int x, int y, int width, String label, boolean active, boolean lit) {
		g.guiSprite(!active ? BUTTON_OFF : lit ? BUTTON_HOVER : BUTTON, x, y, width, 20);
		g.centeredText(Minecraft.getInstance().font, Component.literal(label), x + width / 2, y + 6, active ? 0xFFFFFFFF : 0xFFA0A0A0);
	}

	/** Small note at the top while the effect of My own death plays on the stage. */
	public static void drawEffectNote(Gfx g, int w) {
		var font = Minecraft.getInstance().font;
		int y = 8;
		if (WorldPreview.showsEffectNote()) {
			g.centeredText(font, Component.literal("Only the effect, seen from the side."), w / 2, y, 0xFFE0E0E0);
			g.centeredText(font, Component.literal("Camera, Screen and Respawn show your whole death."), w / 2, y + 11, 0xFFA0A0A0);
			y += 24;
		}
		if (WorldPreview.showsEscHint()) g.centeredText(font, Component.literal("Press Esc to exit"), w / 2, y, 0xFFA0A0A0);
	}
}
