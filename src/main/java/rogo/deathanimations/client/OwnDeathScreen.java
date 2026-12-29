package rogo.deathanimations.client;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import rogo.deathanimations.mixin.DeathScreenAccessor;
//? if >=26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?} else {
/*import net.minecraft.client.gui.GuiGraphics;
*///?}

/**
 * Our death screen: nothing in the way while the death animation plays,
 * then the death message and the buttons come in at the bottom.
 */
public class OwnDeathScreen extends Screen {
	private final DeathScreen vanilla;
	private final Component cause;
	private final boolean hardcore;
	private int ticks = 0;
	private boolean buttonsShown = false;
	private boolean respawning = false;

	public OwnDeathScreen(DeathScreen vanilla) {
		super(Component.literal("Death"));
		this.vanilla = vanilla;
		DeathScreenAccessor accessor = (DeathScreenAccessor) vanilla;
		this.cause = accessor.rda$getCauseOfDeath();
		this.hardcore = accessor.rda$isHardcore();
	}

	public Component cause() {
		return cause;
	}

	/** Come back to this screen with the buttons already showing (e.g. after "Title screen" -> No). */
	public void showButtonsNow() {
		buttonsShown = true;
	}

	@Override
	protected void init() {
		if (!buttonsShown || respawning) return;
		int bw = 150, y = this.height - 34;
		this.addRenderableWidget(Button.builder(
				Component.literal(hardcore ? "Spectate world" : "Respawn"), button -> respawn())
				.bounds(this.width / 2 - bw - 3, y, bw, 20).build());
		this.addRenderableWidget(Button.builder(Component.literal("Title screen"),
				button -> exitToTitle())
				.bounds(this.width / 2 + 3, y, bw, 20).build());
	}

	/** Minecraft's own "Title screen" logic: asks "Are you sure?" first (straight out in hardcore). */
	private void exitToTitle() {
		//? if <1.21.11 {
		/*// before 1.21.11 a screen only gets the game when it's shown, and Minecraft's death screen never was
		vanilla.init(this.minecraft, this.width, this.height);
		*///?}
		((DeathScreenAccessor) vanilla).rda$exitToTitle();
	}

	private static final int FADE_TICKS = 15;
	private static final int CLICK_FADE_TICKS = 5;
	/** after clicking Respawn: short fade to black first, then respawn */
	private int respawnInTicks = -1;

	private boolean autoRespawn() {
		if (hardcore) return false;
		return switch (ModConfig.get().ownDeath.autoRespawnMode) {
			case ON -> true;
			case OFF -> false;
			case SERVER_DEFAULT -> OwnDeath.serverWantsInstantRespawn(); // the server/world has instant respawn on
		};
	}

	@Override
	public void tick() {
		super.tick();
		ticks++;
		if (respawnInTicks > 0 && --respawnInTicks == 0) sendRespawn();
		if (buttonsShown || respawning) return;
		int delay = OwnDeath.cinematicDelayTicks(ModConfig.get().ownDeath, ModConfig.get().settingsFor(Target.MY_DEATH));
		if (autoRespawn()) {
			// fade to black during the animation, respawn while it's black, fade back in after (seamless)
			int fade = Math.min(ModConfig.get().ownDeath.fadeOutTicks, delay);
			if (ticks == Math.max(1, delay - fade)) ScreenFade.fadeOut(fade);
			if (ticks >= delay) {
				respawning = true;
				sendRespawn();
			}
		} else if (ticks >= delay) {
			buttonsShown = true;
			this.rebuildWidgets();
		}
	}

	/** Respawn button: buttons go, quick fade to black, then respawn. */
	private void respawn() {
		if (respawning) return;
		respawning = true;
		buttonsShown = false;
		this.rebuildWidgets();
		ScreenFade.fadeOut(CLICK_FADE_TICKS);
		respawnInTicks = CLICK_FADE_TICKS;
	}

	/**
	 * This screen stays open (black) until the respawn has really happened: if it closed while you're
	 * still dead, Minecraft would put its own death screen back up for a moment (the flash).
	 */
	private void sendRespawn() {
		if (this.minecraft == null || this.minecraft.player == null) return;
		ScreenFade.holdBlack();
		this.minecraft.player.respawn();
	}

	public boolean isRespawning() {
		return respawning;
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	// ------------------------------------------------------------ drawing

	//? if >=26.4 {
	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		drawBackground(new Gfx(graphics));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		drawText(new Gfx(graphics));
	}
	//?}
	//? if >=26.1 <26.4 {
	/*@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		drawBackground(new Gfx(graphics));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		drawText(new Gfx(graphics));
	}
	*///?}
	//? if <26.1 {
	/*@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		drawBackground(new Gfx(graphics));
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		super.render(graphics, mouseX, mouseY, delta);
		drawText(new Gfx(graphics));
	}
	*///?}

	/** No blur and no red screen: you watch the animation. Only a soft dark band under the buttons. */
	private void drawBackground(Gfx g) {
		ScreenEffects.drawOverlay(g); // red edge / darkening, under the buttons
		if (!buttonsShown) return;
		g.gradient(0, this.height - 90, this.width, this.height, 0x00000000, 0xB0000000);
	}

	private void drawText(Gfx g) {
		if (!buttonsShown) return;
		if (cause != null) g.centeredText(this.font, cause, this.width / 2, this.height - 66, 0xFFFFFFFF);
		if (this.minecraft != null && this.minecraft.player != null) {
			g.centeredText(this.font, Component.literal("Score: " + this.minecraft.player.getScore()),
					this.width / 2, this.height - 52, 0xFFFFFF55);
		}
	}
}
