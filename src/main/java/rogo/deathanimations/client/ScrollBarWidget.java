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

/** A scroll bar you can grab and drag (or click anywhere on it to jump there). */
public class ScrollBarWidget extends AbstractWidget {
	private final IntSupplier total;    // how many items the list has
	private final int visibleRows;      // how many fit on screen
	private final IntSupplier scroll;   // first item shown
	private final IntConsumer setScroll;
	private boolean dragging = false;

	public ScrollBarWidget(int x, int y, int width, int height, int visibleRows,
						   IntSupplier total, IntSupplier scroll, IntConsumer setScroll) {
		super(x, y, width, height, Component.literal("Scroll"));
		this.visibleRows = visibleRows;
		this.total = total;
		this.scroll = scroll;
		this.setScroll = setScroll;
	}

	private int maxScroll() {
		return Math.max(0, total.getAsInt() - visibleRows);
	}

	private int barHeight() {
		return Math.max(10, getHeight() * visibleRows / Math.max(1, total.getAsInt()));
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
		if (maxScroll() <= 0) return;
		double track = getHeight() - barHeight();
		double fraction = track <= 0 ? 0 : (mouseY - getY() - barHeight() / 2.0) / track;
		setScroll.accept((int) Math.round(Math.max(0, Math.min(1, fraction)) * maxScroll()));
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
		if (maxScroll() <= 0) return;
		int x = getX(), y = getY(), w = getWidth(), h = getHeight();
		int barY = y + (h - barHeight()) * scroll.getAsInt() / maxScroll();
		g.fill(x + 1, y, x + w, y + h, 0x40FFFFFF);
		int color = dragging ? 0xFFFFFFFF : isHovered() ? 0xFFE0E0E0 : 0xFFB0B0B0;
		g.fill(x + 1, barY, x + w, barY + barHeight(), color);
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
	}
}
