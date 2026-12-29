package rogo.deathanimations.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.PlayerSkin;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** The big text when you die ("ELIMINATED", "GG", your own...) and who killed you. */
public final class DeathText {
	private DeathText() {
	}

	public static void draw(Gfx g, ModConfig.OwnDeathSettings s, double seconds, int w, int h) {
		boolean hasText = !s.deathText.isBlank();
		if (!hasText && s.killerInfo == KillerInfo.OFF) return;
		double t = seconds - s.textDelayTicks / 20.0;
		if (t < 0) return;
		Font font = Minecraft.getInstance().font;
		float cx = w / 2F, cy = h * 0.36F;
		float base = 4F * s.textSize / 100F;
		float scale = base;

		if (hasText) {
			String text = s.deathText;
			float alpha = 1F;
			switch (s.textAnimation) {
				case FADE -> alpha = (float) Math.min(1.0, t / 0.6);
				case POP -> scale = base * (float) easeOutBack(Math.min(1.0, t / 0.35));
				case SLAM -> {
					double p = Math.min(1.0, t / 0.22);
					scale = base * (float) (2.6 - 1.6 * (1 - Math.pow(1 - p, 3)));
					alpha = (float) p;
				}
				case TYPE -> text = text.substring(0, (int) Math.min(text.length(), Math.floor(t * 14)));
			}
			if (!text.isEmpty() && scale > 0.05F) {
				int rgb = switch (s.textColorMode) {
					case CUSTOM -> s.textColor & 0xFFFFFF;
					case RAINBOW -> EffectColor.hsvToRgb((float) (t * 0.35 % 1.0), 0.85F, 1F); // colours slowly cycle
					case AUTO -> 0xE02020;
				};
				int argb = ((int) (alpha * 255) << 24) | rgb;
				g.scaledCenteredText(font, Component.literal(text).withStyle(ChatFormatting.BOLD), cx, cy, scale, argb);
			}
		}

		// "Killed by ..." under it, a moment later
		if (s.killerInfo == KillerInfo.OFF) return;
		double kt = t - (hasText ? 0.5 : 0);
		if (kt < 0) return;
		Killer killer = killer();
		if (killer == null) return;
		float alpha = (float) Math.min(1.0, kt / 0.4);
		int a = (int) (alpha * 255) << 24;
		float infoScale = 1.4F * Math.max(0.7F, s.textSize / 100F);
		Component line = Component.literal("Killed by ").append(Component.literal(killer.name()).withStyle(ChatFormatting.BOLD));
		float y = cy + (hasText ? base * 6 : 0) + 14 * infoScale;
		int textWidth = (int) (font.width(line) * infoScale);
		boolean wantsHead = s.killerInfo == KillerInfo.NAME_AND_HEAD;
		boolean face = wantsHead && killer.skin() != null;                 // players: their skin's face
		boolean mobHead = wantsHead && !face && killer.entity() != null;    // mobs: their real model, zoomed on the head
		int headSize = (int) (12 * infoScale);
		float total = textWidth + (face || mobHead ? headSize + 6 : 0);
		float x = cx - total / 2F;
		int top = (int) (y - headSize / 2F);
		if (face) {
			g.face(killer.skin(), (int) x, top, headSize, a | 0xFFFFFF);
			x += headSize + 6;
		} else if (mobHead && alpha > 0.5F) {
			drawMobHead(g, killer.entity(), (int) x, top, headSize);
			x += headSize + 6;
		} else if (mobHead) {
			x += headSize + 6;
		}
		g.scaledText(font, line, x, y, infoScale, a | 0xFFFFFF);
	}

	private record Killer(String name, PlayerSkin skin, Entity entity) {
	}

	/** Who killed you. No killer: the cause ("Gravity", "Lava"...). /kill, unknown and the preview: you. */
	private static Killer killer() {
		boolean preview = WorldPreview.inPreviewDeath();
		String name = preview ? null : DeathCamera.killerName();
		String cause = preview ? null : DeathCamera.deathCause();
		if (name == null && cause != null) return new Killer(cause, null, null);
		if (name == null) {
			AbstractClientPlayer you = Minecraft.getInstance().player;
			if (you == null) return null;
			return new Killer(you.getName().getString(), you.getSkin(), null);
		}
		Entity entity = DeathCamera.killer();
		PlayerSkin skin = entity instanceof AbstractClientPlayer player ? player.getSkin() : null;
		return new Killer(name, skin, entity);
	}

	/** The mob's own model, looking at you, zoomed in so its head fills the little box. */
	private static void drawMobHead(Gfx g, Entity entity, int x, int y, int size) {
		try {
			//? if >=1.21.9 {
			EntityRenderState state = Minecraft.getInstance().getEntityRenderDispatcher().extractEntity(entity, 1F);
			state.lightCoords = 15728880; // full bright
			//?} else {
			/*EntityRenderState state = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity).createRenderState(entity, 1F);
			if (state instanceof DeathRenderState extra) extra.rda$setOffset(0, 0, 0); // the head stays in its box
			*///?}
			//? if <1.21.5 {
			/*EntityRenderers.tag(state, entity.getType());
			*///?}
			if (state instanceof LivingEntityRenderState living) {
				living.bodyRot = 180F;
				living.yRot = 0F;
				living.xRot = 0F;
				living.deathTime = 0F;
				living.hasRedOverlay = false;
				living.walkAnimationSpeed = 0F;
			}
			// tall mobs (zombie, skeleton...): zoom on the head. Small / flat ones (slime, spider...): the whole mob.
			float height = entity.getBbHeight(), width = entity.getBbWidth();
			boolean wholeBody = height <= 1.0F || width >= height * 0.9F;
			float scale, centerY;
			if (wholeBody) {
				scale = size / (Math.max(height, width) * 1.1F);
				centerY = height / 2F;
			} else {
				scale = size / 0.75F;
				centerY = entity.getEyeHeight() - 0.1F; // eyes in the middle of the box
			}
			Vector3f translation = new Vector3f(0F, centerY, 0F);
			Quaternionf rotation = new Quaternionf().rotateZ((float) Math.PI);
			Quaternionf camera = new Quaternionf(); // straight from the front
			g.entity(state, scale, translation, rotation, camera, x, y, x + size, y + size);
		} catch (RuntimeException ignored) {
			// some modded mob can't be drawn like this: just leave the head out
		}
	}

	private static double easeOutBack(double x) {
		double c1 = 1.70158, c3 = c1 + 1;
		return 1 + c3 * Math.pow(x - 1, 3) + c1 * Math.pow(x - 1, 2);
	}
}
