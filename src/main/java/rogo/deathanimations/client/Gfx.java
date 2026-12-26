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

	/** Text drawn bigger (scale 2 = twice as big), centred on (x, y). */
	public void scaledCenteredText(Font font, Component text, float x, float y, float scale, int argb) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(scale, scale);
		centeredText(font, text, 0, -4, argb);
		g.pose().popMatrix();
	}

	/** Text drawn bigger, starting at (x, y) = its left middle. */
	public void scaledText(Font font, Component text, float x, float y, float scale, int argb) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(scale, scale);
		text(font, text, 0, -4, argb);
		g.pose().popMatrix();
	}

	/** A player's face (with hat layer), like in the tab list. argb tints it (use alpha to fade). */
	public void face(net.minecraft.world.entity.player.PlayerSkin skin, int x, int y, int size, int argb) {
		//? if >=26.1 {
		net.minecraft.client.gui.components.PlayerFaceExtractor.extractRenderState(g, skin, x, y, size, argb);
		//?} else {
		/*net.minecraft.client.gui.components.PlayerFaceRenderer.draw(g, skin, x, y, size, argb);
		*///?}
	}

	/** Draws one of Minecraft's GUI sprites (like widget/tab_selected), stretched the vanilla way. */
	public void guiSprite(net.minecraft.resources.Identifier sprite, int x, int y, int width, int height) {
		//? if >=26.1 {
		g.blitSprite(GuiPipeline.TEXTURED, sprite, x, y, width, height);
		//?} else {
		/*g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, width, height);
		*///?}
	}

	/** Minecraft's line under a header (like under the tabs in Create World). */
	public void headerSeparator(int x, int y, int width) {
		//? if >=26.1 {
		g.blit(GuiPipeline.TEXTURED, net.minecraft.client.gui.screens.Screen.HEADER_SEPARATOR, x, y, 0F, 0F, width, 2, 32, 2);
		//?} else {
		/*net.minecraft.resources.Identifier texture = net.minecraft.client.Minecraft.getInstance().level == null
				? net.minecraft.client.gui.screens.Screen.HEADER_SEPARATOR : net.minecraft.client.gui.screens.Screen.INWORLD_HEADER_SEPARATOR;
		g.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 0F, 0F, width, 2, 32, 2);
		*///?}
	}

	/** Minecraft's own separator line (like above the buttons in vanilla menus), width pixels wide. */
	public void footerSeparator(int x, int y, int width) {
		//? if >=26.1 {
		g.blit(GuiPipeline.TEXTURED, net.minecraft.client.gui.screens.Screen.FOOTER_SEPARATOR, x, y, 0F, 0F, width, 2, 32, 2);
		//?} else {
		/*net.minecraft.resources.Identifier texture = net.minecraft.client.Minecraft.getInstance().level == null
				? net.minecraft.client.gui.screens.Screen.FOOTER_SEPARATOR : net.minecraft.client.gui.screens.Screen.INWORLD_FOOTER_SEPARATOR;
		g.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 0F, 0F, width, 2, 32, 2);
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
