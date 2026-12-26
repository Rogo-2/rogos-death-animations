package rogo.deathanimations.client;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
//? if >=26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?} else {
/*import net.minecraft.client.gui.GuiGraphics;
*///?}

import java.util.function.DoubleConsumer;

/** Invisible area over the preview box: hold the mouse and drag left / right to turn the model. */
public class PreviewDragWidget extends AbstractWidget {
	private final DoubleConsumer onDrag;

	public PreviewDragWidget(int x, int y, int width, int height, DoubleConsumer onDrag) {
		super(x, y, width, height, Component.literal("Turn the preview"));
		this.onDrag = onDrag;
	}

	@Override
	public void onClick(MouseButtonEvent event, boolean doubleClick) {
	}

	@Override
	protected void onDrag(MouseButtonEvent event, double dragX, double dragY) {
		onDrag.accept(dragX);
	}

	//? if >=26.1 {
	@Override
	protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
	}
	//?} else {
	/*@Override
	protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
	}
	*///?}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
	}

	@Override
	public void playDownSound(net.minecraft.client.sounds.SoundManager soundManager) {
		// no click sound when grabbing the preview
	}
}
