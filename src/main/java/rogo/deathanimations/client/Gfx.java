package rogo.deathanimations.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.network.chat.Component;
import org.joml.Quaternionf;
import org.joml.Vector3f;
//? if >=26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?} else {
/*import net.minecraft.client.gui.GuiGraphics;
*///?}
//? if >=26.4 {
import net.minecraft.client.gui.GuiPipeline;
//?}
//? if >=1.21.6 <26.4 {
/*import net.minecraft.client.renderer.RenderPipelines;
*///?}
//? if <1.21.6 {
/*import net.minecraft.client.renderer.RenderType;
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

	/**
	 * Draws something in front of everything drawn before it, like an open dropdown.
	 * Before 1.21.6 Minecraft draws all text after all boxes, so text from behind would show through.
	 */
	public void onTop(Runnable draw) {
		//? if <1.21.6 {
		/*g.flush(); // finish what's behind first
		g.pose().pushPose();
		g.pose().translate(0F, 0F, 400F); // and draw in front of it, like Minecraft's own tooltips
		draw.run();
		g.flush();
		g.pose().popPose();
		*///?} else {
		draw.run();
		//?}
	}

	/**
	 * Before 1.21.6 Minecraft drew text with almost no opacity (under 4 of 255) fully solid, so fading text
	 * flashed at the very start and end of a fade. Such text is invisible anyway, so it's simply not drawn.
	 */
	private static boolean nearlyInvisible(int argb) {
		return (argb & 0xFC000000) == 0;
	}

	/** Only draw inside this rectangle until endClip(). */
	public void clip(int x1, int y1, int x2, int y2) {
		g.enableScissor(x1, y1, x2, y2);
	}

	public void endClip() {
		g.disableScissor();
	}

	public void text(Font font, Component text, int x, int y, int argb) {
		if (nearlyInvisible(argb)) return;
		//? if >=26.1 {
		g.text(font, text, x, y, argb);
		//?} else {
		/*g.drawString(font, text, x, y, argb);
		*///?}
	}

	public void text(Font font, net.minecraft.util.FormattedCharSequence text, int x, int y, int argb) {
		if (nearlyInvisible(argb)) return;
		//? if >=26.1 {
		g.text(font, text, x, y, argb);
		//?} else {
		/*g.drawString(font, text, x, y, argb);
		*///?}
	}

	public void centeredText(Font font, Component text, int x, int y, int argb) {
		if (nearlyInvisible(argb)) return;
		//? if >=26.1 {
		g.centeredText(font, text, x, y, argb);
		//?} else {
		/*g.drawCenteredString(font, text, x, y, argb);
		*///?}
	}

	/** Text drawn bigger (scale 2 = twice as big), centred on (x, y). */
	public void scaledCenteredText(Font font, Component text, float x, float y, float scale, int argb) {
		if (nearlyInvisible(argb)) return;
		//? if >=1.21.6 {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(scale, scale);
		centeredText(font, text, 0, -4, argb);
		g.pose().popMatrix();
		//?} else {
		/*g.pose().pushPose();
		g.pose().translate(x, y, 0F);
		g.pose().scale(scale, scale, 1F);
		centeredText(font, text, 0, -4, argb);
		g.pose().popPose();
		*///?}
	}

	/** Text drawn bigger, starting at (x, y) = its left middle. */
	public void scaledText(Font font, Component text, float x, float y, float scale, int argb) {
		if (nearlyInvisible(argb)) return;
		//? if >=1.21.6 {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(scale, scale);
		text(font, text, 0, -4, argb);
		g.pose().popMatrix();
		//?} else {
		/*g.pose().pushPose();
		g.pose().translate(x, y, 0F);
		g.pose().scale(scale, scale, 1F);
		text(font, text, 0, -4, argb);
		g.pose().popPose();
		*///?}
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
		//? if >=26.4 {
		g.blitSprite(GuiPipeline.TEXTURED, sprite, x, y, width, height);
		//?}
		//? if >=1.21.6 <26.4 {
		/*g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, width, height);
		*///?}
		//? if <1.21.6 {
		/*g.blitSprite(RenderType::guiTextured, sprite, x, y, width, height);
		*///?}
	}

	/** Minecraft's line under a header (like under the tabs in Create World). */
	public void headerSeparator(int x, int y, int width) {
		//? if >=26.4 {
		g.blit(GuiPipeline.TEXTURED, net.minecraft.client.gui.screens.Screen.HEADER_SEPARATOR, x, y, 0F, 0F, width, 2, 32, 2);
		//?}
		//? if >=1.21.6 <26.4 {
		/*net.minecraft.resources.Identifier texture = net.minecraft.client.Minecraft.getInstance().level == null
				? net.minecraft.client.gui.screens.Screen.HEADER_SEPARATOR : net.minecraft.client.gui.screens.Screen.INWORLD_HEADER_SEPARATOR;
		g.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 0F, 0F, width, 2, 32, 2);
		*///?}
		//? if <1.21.6 {
		/*net.minecraft.resources.Identifier texture = net.minecraft.client.Minecraft.getInstance().level == null
				? net.minecraft.client.gui.screens.Screen.HEADER_SEPARATOR : net.minecraft.client.gui.screens.Screen.INWORLD_HEADER_SEPARATOR;
		g.blit(RenderType::guiTextured, texture, x, y, 0F, 0F, width, 2, 32, 2);
		*///?}
	}

	/** Minecraft's own separator line (like above the buttons in vanilla menus), width pixels wide. */
	public void footerSeparator(int x, int y, int width) {
		//? if >=26.4 {
		g.blit(GuiPipeline.TEXTURED, net.minecraft.client.gui.screens.Screen.FOOTER_SEPARATOR, x, y, 0F, 0F, width, 2, 32, 2);
		//?}
		//? if >=1.21.6 <26.4 {
		/*net.minecraft.resources.Identifier texture = net.minecraft.client.Minecraft.getInstance().level == null
				? net.minecraft.client.gui.screens.Screen.FOOTER_SEPARATOR : net.minecraft.client.gui.screens.Screen.INWORLD_FOOTER_SEPARATOR;
		g.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 0F, 0F, width, 2, 32, 2);
		*///?}
		//? if <1.21.6 {
		/*net.minecraft.resources.Identifier texture = net.minecraft.client.Minecraft.getInstance().level == null
				? net.minecraft.client.gui.screens.Screen.FOOTER_SEPARATOR : net.minecraft.client.gui.screens.Screen.INWORLD_FOOTER_SEPARATOR;
		g.blit(RenderType::guiTextured, texture, x, y, 0F, 0F, width, 2, 32, 2);
		*///?}
	}

	/** Draws a texture from an atlas (used for the real particle pictures), tinted with argb. */
	public void sprite(TextureAtlasSprite sprite, int x, int y, int width, int height, int argb) {
		//? if >=26.4 {
		g.blitSprite(GuiPipeline.TEXTURED, sprite, x, y, width, height, argb);
		//?}
		//? if >=1.21.6 <26.4 {
		/*g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, width, height, argb);
		*///?}
		//? if <1.21.6 {
		/*g.blitSprite(RenderType::guiTextured, sprite, x, y, width, height, argb);
		*///?}
	}

	/** Draws a player or mob model in a box, like the inventory does. */
	public void entity(EntityRenderState state, float scale, Vector3f translation, Quaternionf rotation,
					   Quaternionf cameraRotation, int x1, int y1, int x2, int y2) {
		//? if >=26.1 {
		g.entity(state, scale, translation, rotation, cameraRotation, x1, y1, x2, y2);
		//?}
		//? if >=1.21.6 <26.1 {
		/*g.submitEntityRenderState(state, scale, translation, rotation, cameraRotation, x1, y1, x2, y2);
		*///?}
		//? if <1.21.6 {
		/*// before 1.21.6 the GUI drew models straight away, the way the inventory does it
		g.enableScissor(x1, y1, x2, y2);
		com.mojang.blaze3d.vertex.PoseStack pose = g.pose();
		pose.pushPose();
		pose.translate((x1 + x2) / 2.0, (y1 + y2) / 2.0, 50.0);
		pose.scale(scale, scale, -scale);
		pose.translate(translation.x, translation.y, translation.z);
		pose.mulPose(rotation);
		g.flush();
		com.mojang.blaze3d.platform.Lighting.setupForEntityInInventory();
		net.minecraft.client.renderer.entity.EntityRenderDispatcher dispatcher = net.minecraft.client.Minecraft.getInstance().getEntityRenderDispatcher();
		if (cameraRotation != null) dispatcher.overrideCameraOrientation(cameraRotation.conjugate(new Quaternionf()).rotateY((float) Math.PI));
		dispatcher.setRenderShadow(false);
		g.drawSpecial(buffers -> EntityRenderers.render(state, pose, buffers));
		g.flush();
		dispatcher.setRenderShadow(true);
		pose.popPose();
		com.mojang.blaze3d.platform.Lighting.setupFor3DItems();
		g.disableScissor();
		*///?}
	}
}
