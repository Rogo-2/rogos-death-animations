package rogo.deathanimations.client;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
//? if >=1.21.9 {
/*import net.minecraft.client.input.MouseButtonEvent;
*///?}
import net.minecraft.network.chat.Component;
//? if >=26.1 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?} else {
import net.minecraft.client.gui.GuiGraphics;
//?}

import java.util.function.IntConsumer;

/**
 * Colour box picker: a square where left-right is how strong the colour is and up-down is brightness,
 * with a rainbow slider underneath that picks the colour shown in the square.
 */
public class ColorPickerWidget extends AbstractWidget {
	private static final int BAR_HEIGHT = 8;
	private static final int GAP = 3;

	private float hue;
	private float saturation;
	private float brightness;
	private final IntConsumer onChange;
	/** what the current mouse drag is moving: the box or the rainbow bar */
	private boolean draggingBar = false;

	public ColorPickerWidget(int x, int y, int width, int height, int rgb, IntConsumer onChange) {
		super(x, y, width, height, Component.literal("Colour"));
		this.onChange = onChange;
		setColor(rgb);
	}

	public void setColor(int rgb) {
		float[] hsv = EffectColor.rgbToHsv(rgb);
		// keep the hue when the colour is grey/black, so the box doesn't jump to red
		if (hsv[1] > 0.001F && hsv[2] > 0.001F) this.hue = hsv[0];
		this.saturation = hsv[1];
		this.brightness = hsv[2];
	}

	public int color() {
		return EffectColor.hsvToRgb(hue, saturation, brightness);
	}

	private int boxBottom() {
		return getY() + getHeight() - BAR_HEIGHT - GAP;
	}

	//? if >=1.21.9 {
	/*@Override
	public void onClick(MouseButtonEvent event, boolean doubleClick) {
		draggingBar = event.y() >= boxBottom();
		pick(event.x(), event.y());
	}
	*///?} else {
	@Override
	public void onClick(double mouseX, double mouseY) {
		draggingBar = mouseY >= boxBottom();
		pick(mouseX, mouseY);
	}
	//?}

	//? if >=1.21.9 {
	/*@Override
	protected void onDrag(MouseButtonEvent event, double dragX, double dragY) {
		pick(event.x(), event.y());
	}
	*///?} else {
	@Override
	protected void onDrag(double mouseX, double mouseY, double dragX, double dragY) {
		pick(mouseX, mouseY);
	}
	//?}

	private void pick(double mouseX, double mouseY) {
		float fx = (float) Math.max(0, Math.min(1, (mouseX - getX()) / (getWidth() - 1)));
		if (draggingBar) {
			hue = fx;
		} else {
			saturation = fx;
			brightness = 1F - (float) Math.max(0, Math.min(1, (mouseY - getY()) / (boxBottom() - getY() - 1)));
		}
		onChange.accept(color());
	}

	//? if >=26.4 {
	/*@Override
	protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
		draw(new Gfx(graphics));
	}
	*///?}
	//? if >=26.1 <26.4 {
	/*@Override
	protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		draw(new Gfx(graphics));
	}
	*///?}
	//? if <26.1 {
	@Override
	protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		draw(new Gfx(graphics));
	}
	//?}

	private void draw(Gfx g) {
		int x = getX(), y = getY(), w = getWidth(), boxH = boxBottom() - y;
		float alpha = this.active ? 1F : 0.35F;
		int a = ((int) (alpha * 255)) << 24;

		// the colour box: one thin column at a time, from white (left) to full colour (right), fading to black downwards
		for (int i = 0; i < w; i++) {
			int top = EffectColor.hsvToRgb(hue, i / (float) (w - 1), 1F);
			g.gradient(x + i, y, x + i + 1, y + boxH, a | top, a);
		}
		// the rainbow bar
		int barY = boxBottom() + GAP;
		for (int i = 0; i < w; i++) {
			g.fill(x + i, barY, x + i + 1, barY + BAR_HEIGHT, a | EffectColor.hsvToRgb(i / (float) w, 1F, 1F));
		}
		if (!this.active) return;

		// markers
		int mx = x + Math.round(saturation * (w - 1));
		int my = y + Math.round((1F - brightness) * (boxH - 1));
		outline(g, mx - 2, my - 2, mx + 3, my + 3, 0xFFFFFFFF);
		outline(g, mx - 3, my - 3, mx + 4, my + 4, 0xFF000000);
		int hx = x + Math.round(hue * (w - 1));
		outline(g, hx - 1, barY - 1, hx + 2, barY + BAR_HEIGHT + 1, 0xFFFFFFFF);
	}

	private static void outline(Gfx g, int x1, int y1, int x2, int y2, int color) {
		g.fill(x1, y1, x2, y1 + 1, color);
		g.fill(x1, y2 - 1, x2, y2, color);
		g.fill(x1, y1, x1 + 1, y2, color);
		g.fill(x2 - 1, y1, x2, y2, color);
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
	}
}
