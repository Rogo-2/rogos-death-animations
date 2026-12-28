package rogo.deathanimations.client;

import net.minecraft.client.Minecraft;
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

import java.util.List;
import java.util.function.IntConsumer;

/**
 * The open list of a dropdown: dark rows with a white frame, so it clearly sits on top of the settings
 * (not more of the same grey buttons). The row under the mouse lights up, the chosen one is yellow.
 */
public class DropdownList extends AbstractWidget {
	private static final int ROW = 14;
	private final List<String> labels;
	private final List<String> tips; // null = no hover boxes
	private final int selected, cols, rows;
	private final IntConsumer pick;
	private int lastHover = -2;

	public DropdownList(int x, int y, int width, int maxBottom, List<String> labels, List<String> tips, int selected, IntConsumer pick) {
		super(x, y, width, 10, Component.literal("Choices"));
		this.labels = labels;
		this.tips = tips;
		this.selected = selected;
		this.pick = pick;
		int rowsFit = Math.max(1, (maxBottom - y - 4) / ROW);
		this.cols = Math.max(1, Math.min(3, (labels.size() + rowsFit - 1) / rowsFit));
		this.rows = (labels.size() + cols - 1) / cols;
		this.height = rows * ROW + 4;
	}

	public static int rowHeight() {
		return ROW;
	}

	private int indexAt(double mx, double my) {
		if (!isMouseOver(mx, my)) return -1;
		int colW = getWidth() / cols;
		int col = Math.min(cols - 1, (int) ((mx - getX()) / colW));
		int row = (int) ((my - getY() - 2) / ROW);
		if (row < 0 || row >= rows) return -1;
		int i = col * rows + row;
		return i < labels.size() ? i : -1;
	}

	//? if >=1.21.9 {
	/*@Override
	public void onClick(MouseButtonEvent event, boolean doubleClick) {
		int i = indexAt(event.x(), event.y());
		if (i >= 0) pick.accept(i);
	}
	*///?} else {
	@Override
	public void onClick(double mouseX, double mouseY) {
		int i = indexAt(mouseX, mouseY);
		if (i >= 0) pick.accept(i);
	}
	//?}

	private void draw(Gfx g, int mouseX, int mouseY) {
		int x = getX(), y = getY(), w = getWidth(), h = getHeight();
		g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFFFFFFFF); // white frame
		g.fill(x, y, x + w, y + h, 0xF0101010);                 // dark inside
		var font = Minecraft.getInstance().font;
		int colW = w / cols, hover = indexAt(mouseX, mouseY);
		for (int i = 0; i < labels.size(); i++) {
			int col = i / rows, row = i % rows;
			int rx = x + col * colW, ry = y + 2 + row * ROW, rw = col == cols - 1 ? w - col * colW : colW;
			if (i == hover) g.fill(rx + 1, ry, rx + rw - 1, ry + ROW, 0xFF3C3C3C);
			int color = i == selected ? 0xFFFFFF55 : i == hover ? 0xFFFFFFFF : 0xFFC8C8C8;
			g.text(font, Component.literal(labels.get(i)), rx + 6, ry + 3, color);
			if (col > 0 && row == 0) g.fill(rx, y + 1, rx + 1, y + h - 1, 0xFF404040); // line between columns
			if (i == 0 && labels.size() > 1) g.fill(rx + 3, ry + ROW, rx + rw - 3, ry + ROW + 1, 0xFF808080); // line under the first choice
		}
		// hover box for the row under the mouse: drawn right next to that row (a normal hover box went under the whole list)
		if (hover != lastHover) {
			lastHover = hover;
			hoverSince = System.nanoTime();
		}
		if (tips != null && hover >= 0 && System.nanoTime() - hoverSince >= 500_000_000L) {
			int col = hover / rows, row = hover % rows;
			int rowLeft = x + col * colW, rowY = y + 2 + row * ROW;
			drawHoverBox(g, font, tips.get(hover), x + w, rowLeft + 6 + font.width(labels.get(hover)), rowY);
		}
	}

	private long hoverSince = 0L;

	/** A box that looks like Minecraft's hover box, to the right of the list (or to the left if there's no room). */
	private void drawHoverBox(Gfx g, net.minecraft.client.gui.Font font, String text, int listRight, int nameEnd, int rowY) {
		java.util.List<net.minecraft.util.FormattedCharSequence> lines = new java.util.ArrayList<>();
		for (String part : text.split("\n")) lines.addAll(font.split(Component.literal(part), 170));
		int boxW = 0;
		for (var line : lines) boxW = Math.max(boxW, font.width(line));
		int boxH = lines.size() * 10 - 2;
		int screenW = Minecraft.getInstance().getWindow().getGuiScaledWidth();
		int screenH = Minecraft.getInstance().getWindow().getGuiScaledHeight();
		// inside the list, on its empty right side; outside it only if the list is too narrow
		int bx = listRight - boxW - 8;
		int by = Math.max(getY() + 5, Math.min(rowY + 1, getY() + getHeight() - boxH - 5));
		if (bx < nameEnd + 24) {
			bx = Math.min(listRight + 8, screenW - boxW - 4);
			by = Math.max(4, Math.min(rowY + 1, screenH - boxH - 4));
		}
		// a thin line from the end of the name to the box, so you can see which choice it's about
		int lineY = rowY + ROW / 2;
		if (bx - 4 > nameEnd + 8) g.fill(nameEnd + 4, lineY, bx - 4, lineY + 1, 0xFF8060C0);
		g.fill(bx - 3, by - 4, bx + boxW + 3, by + boxH + 4, 0xF0100010);         // dark purple inside
		g.fill(bx - 4, by - 3, bx - 3, by + boxH + 3, 0xF0100010);
		g.fill(bx + boxW + 3, by - 3, bx + boxW + 4, by + boxH + 3, 0xF0100010);
		g.gradient(bx - 3, by - 3, bx - 2, by + boxH + 3, 0x505000FF, 0x5028007F); // purple frame
		g.gradient(bx + boxW + 2, by - 3, bx + boxW + 3, by + boxH + 3, 0x505000FF, 0x5028007F);
		g.fill(bx - 3, by - 3, bx + boxW + 3, by - 2, 0x505000FF);
		g.fill(bx - 3, by + boxH + 2, bx + boxW + 3, by + boxH + 3, 0x5028007F);
		for (int i = 0; i < lines.size(); i++) g.text(font, lines.get(i), bx, by + i * 10, 0xFFFFFFFF);
	}

	//? if >=26.4 {
	/*@Override
	protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
		var mc = Minecraft.getInstance();
		double mx = mc.mouseHandler.getScaledXPos(mc.getWindow());
		double my = mc.mouseHandler.getScaledYPos(mc.getWindow());
		draw(new Gfx(graphics), (int) mx, (int) my);
	}
	*///?}
	//? if >=26.1 <26.4 {
	/*@Override
	protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		var mc = Minecraft.getInstance();
		double mx = mc.mouseHandler.getScaledXPos(mc.getWindow());
		double my = mc.mouseHandler.getScaledYPos(mc.getWindow());
		draw(new Gfx(graphics), (int) mx, (int) my);
	}
	*///?}
	//? if <26.1 {
	@Override
	protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		Gfx g = new Gfx(graphics);
		g.onTop(() -> draw(g, mouseX, mouseY));
	}
	//?}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
	}
}
