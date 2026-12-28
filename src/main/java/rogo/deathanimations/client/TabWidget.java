package rogo.deathanimations.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
//? if >=1.21.9 {
/*import net.minecraft.client.input.MouseButtonEvent;
*///?}
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
//? if >=26.1 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?} else {
import net.minecraft.client.gui.GuiGraphics;
//?}

/** A tab at the top, drawn with Minecraft's own tab textures (the open one is raised and lighter). */
public class TabWidget extends AbstractWidget {
	private static final ResourceLocation TAB = ResourceLocation.withDefaultNamespace("widget/tab");
	private static final ResourceLocation TAB_HOVER = ResourceLocation.withDefaultNamespace("widget/tab_highlighted");
	private static final ResourceLocation SELECTED = ResourceLocation.withDefaultNamespace("widget/tab_selected");
	private static final ResourceLocation SELECTED_HOVER = ResourceLocation.withDefaultNamespace("widget/tab_selected_highlighted");

	private final boolean selected;
	private final Runnable onPress;

	public TabWidget(int x, int y, int width, int height, Component label, boolean selected, Runnable onPress) {
		super(x, y, width, height, label);
		this.selected = selected;
		this.onPress = onPress;
	}

	//? if >=1.21.9 {
	/*@Override
	public void onClick(MouseButtonEvent event, boolean doubleClick) {
		if (!selected) onPress.run();
	}
	*///?} else {
	@Override
	public void onClick(double mouseX, double mouseY) {
		if (!selected) onPress.run();
	}
	//?}

	private void draw(Gfx g) {
		boolean hover = this.isHovered();
		g.guiSprite(selected ? (hover ? SELECTED_HOVER : SELECTED) : (hover ? TAB_HOVER : TAB),
				getX(), getY(), getWidth(), getHeight());
		var font = Minecraft.getInstance().font;
		int color = selected ? 0xFFFFFFFF : 0xFFA0A0A0;
		// the closed tabs are drawn 2 pixels lower; the open one also has its underline, so it needs a bit more room
		int top = getY() + (selected ? 0 : 2), block = selected ? 11 : 8;
		int textY = top + (getY() + getHeight() - top - block) / 2;
		g.centeredText(font, getMessage(), getX() + getWidth() / 2, textY, color);
		if (selected) { // vanilla underlines the open tab's name
			int w = font.width(getMessage());
			int x = getX() + (getWidth() - w) / 2;
			g.fill(x, textY + 10, x + w, textY + 11, color);
		}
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

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		this.defaultButtonNarrationText(output);
	}
}
