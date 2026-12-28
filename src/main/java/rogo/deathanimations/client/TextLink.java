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

/** Underlined text you can click, like a link on a web page (lighter while the mouse is on it). */
public class TextLink extends AbstractWidget {
	private final Runnable onClick;

	public TextLink(int x, int y, Component text, Runnable onClick) {
		super(x, y, Minecraft.getInstance().font.width(text), 10, text);
		this.onClick = onClick;
	}

	//? if >=1.21.9 {
	/*@Override
	public void onClick(MouseButtonEvent event, boolean doubleClick) {
		onClick.run();
	}
	*///?} else {
	@Override
	public void onClick(double mouseX, double mouseY) {
		onClick.run();
	}
	//?}

	private void draw(Gfx g) {
		int color = isHovered() ? 0xFF9FD4FF : 0xFF5FB0FF;
		g.text(Minecraft.getInstance().font, getMessage().copy().withStyle(net.minecraft.ChatFormatting.UNDERLINE), getX(), getY(), color);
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
