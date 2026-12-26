package rogo.deathanimations.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
//? if >=26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?} else {
/*import net.minecraft.client.gui.GuiGraphics;
*///?}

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

	@Override
	public void onClick(MouseButtonEvent event, boolean doubleClick) {
		int i = indexAt(event.x(), event.y());
		if (i >= 0) pick.accept(i);
	}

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
		// hover box for the row under the mouse
		if (hover != lastHover) {
			lastHover = hover;
			setTooltip(tips != null && hover >= 0 ? Tooltip.create(Component.literal(tips.get(hover))) : null);
		}
	}

	//? if >=26.1 {
	@Override
	protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
		var mc = Minecraft.getInstance();
		double mx = mc.mouseHandler.getScaledXPos(mc.getWindow());
		double my = mc.mouseHandler.getScaledYPos(mc.getWindow());
		draw(new Gfx(graphics), (int) mx, (int) my);
	}
	//?} else {
	/*@Override
	protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		draw(new Gfx(graphics), mouseX, mouseY);
	}
	*///?}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
	}
}
