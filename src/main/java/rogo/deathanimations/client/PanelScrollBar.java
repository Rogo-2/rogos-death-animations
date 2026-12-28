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
import java.util.function.IntSupplier;

/** The scroll bar next to the settings: grab and drag it, or click it to jump. Scrolls in pixels. */
public class PanelScrollBar extends AbstractWidget {
	private final IntSupplier max;      // how far it can scroll (pixels)
	private final IntSupplier scroll;   // how far it's scrolled now
	private final IntConsumer setScroll;
	private boolean dragging = false;

	public PanelScrollBar(int x, int y, int width, int height, IntSupplier max, IntSupplier scroll, IntConsumer setScroll) {
		super(x, y, width, height, Component.literal("Scroll"));
		this.max = max;
		this.scroll = scroll;
		this.setScroll = setScroll;
	}

	private int barHeight() {
		int h = getHeight();
		return Math.max(16, h * h / (h + Math.max(1, max.getAsInt())));
	}

	//? if >=1.21.9 {
	/*@Override
	public void onClick(MouseButtonEvent event, boolean doubleClick) {
		dragging = true;
		moveTo(event.y());
	}
	*///?} else {
	@Override
	public void onClick(double mouseX, double mouseY) {
		dragging = true;
		moveTo(mouseY);
	}
	//?}

	//? if >=1.21.9 {
	/*@Override
	protected void onDrag(MouseButtonEvent event, double dragX, double dragY) {
		moveTo(event.y());
	}
	*///?} else {
	@Override
	protected void onDrag(double mouseX, double mouseY, double dragX, double dragY) {
		moveTo(mouseY);
	}
	//?}

	//? if >=1.21.9 {
	/*@Override
	public void onRelease(MouseButtonEvent event) {
		dragging = false;
	}
	*///?} else {
	@Override
	public void onRelease(double mouseX, double mouseY) {
		dragging = false;
	}
	//?}

	/** The bar's middle follows the mouse. */
	private void moveTo(double mouseY) {
		int m = max.getAsInt();
		if (m <= 0) return;
		double track = getHeight() - barHeight();
		double fraction = track <= 0 ? 0 : (mouseY - getY() - barHeight() / 2.0) / track;
		setScroll.accept((int) Math.round(Math.max(0, Math.min(1, fraction)) * m));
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
		int m = max.getAsInt();
		if (m <= 0) return;
		int x = getX(), y = getY(), w = getWidth(), h = getHeight();
		int barY = y + (h - barHeight()) * Math.min(m, scroll.getAsInt()) / m;
		g.fill(x, y, x + w, y + h, 0x40FFFFFF);
		int color = dragging ? 0xFFFFFFFF : isHovered() ? 0xFFE0E0E0 : 0xFFB0B0B0;
		g.fill(x, barY, x + w, barY + barHeight(), color);
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
	}
}
