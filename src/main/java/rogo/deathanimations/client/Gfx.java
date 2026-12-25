package rogo.deathanimations.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.network.chat.Component;
import org.joml.Quaternionf;
import org.joml.Vector3f;
//? if >=26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
//?} else {
/*import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
*///?}

/**
 * Drawing on screens works a bit differently in old and new Minecraft.
 * This small wrapper hides the difference, so the rest of the mod is the same for every version.
 */
public final class Gfx {
	//? if >=26.1 {
	private final GuiGraphicsExtractor g;

	public Gfx(GuiGraphicsExtractor g) {
		this.g = g;
	}
	//?} else {
	/*private final GuiGraphics g;

	public Gfx(GuiGraphics g) {
		this.g = g;
	}
	*///?}

	public void fill(int x1, int y1, int x2, int y2, int argb) {
		g.fill(x1, y1, x2, y2, argb);
	}

	/** Top colour fading to bottom colour. */
	public void gradient(int x1, int y1, int x2, int y2, int topArgb, int bottomArgb) {
		g.fillGradient(x1, y1, x2, y2, topArgb, bottomArgb);
	}

	/** Only draw inside this rectangle until endClip(). */
	public void clip(int x1, int y1, int x2, int y2) {
		g.enableScissor(x1, y1, x2, y2);
	}

	public void endClip() {
		g.disableScissor();
	}

	public void text(Font font, Component text, int x, int y, int argb) {
		//? if >=26.1 {
		g.text(font, text, x, y, argb);
		//?} else {
		/*g.drawString(font, text, x, y, argb);
		*///?}
	}

	public void text(Font font, net.minecraft.util.FormattedCharSequence text, int x, int y, int argb) {
		//? if >=26.1 {
		g.text(font, text, x, y, argb);
		//?} else {
		/*g.drawString(font, text, x, y, argb);
		*///?}
	}

	public void centeredText(Font font, Component text, int x, int y, int argb) {
		//? if >=26.1 {
		g.centeredText(font, text, x, y, argb);
		//?} else {
		/*g.drawCenteredString(font, text, x, y, argb);
		*///?}
	}

	/** Draws a texture from an atlas (used for the real particle pictures), tinted with argb. */
	public void sprite(TextureAtlasSprite sprite, int x, int y, int width, int height, int argb) {
		//? if >=26.1 {
		g.blitSprite(GuiPipeline.TEXTURED, sprite, x, y, width, height, argb);
		//?} else {
		/*g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, width, height, argb);
		*///?}
	}

	/** Draws a player or mob model in a box, like the inventory does. */
	public void entity(EntityRenderState state, float scale, Vector3f translation, Quaternionf rotation,
					   Quaternionf cameraRotation, int x1, int y1, int x2, int y2) {
		//? if >=26.1 {
		g.entity(state, scale, translation, rotation, cameraRotation, x1, y1, x2, y2);
		//?} else {
		/*g.submitEntityRenderState(state, scale, translation, rotation, cameraRotation, x1, y1, x2, y2);
		*///?}
	}
}
