package rogo.deathanimations.client;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
//? if >=26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?} else {
/*import net.minecraft.client.gui.GuiGraphics;
*///?}

/** Stage settings, opened from the button next to Preview on stage. */
public class StageSettingsScreen extends Screen {
	private final Screen back;
	/** how they were when the screen opened, for Cancel */
	private final PreviewTime time;
	private final PreviewWeather weather;
	private final boolean flatSound;
	private final boolean crosshair, quality, chat;
	private final int distance, circleSpeed;
	private final PreviewAngle angle;

	private final boolean hoverBoxes;
	private final java.util.List<Object[]> sections = new java.util.ArrayList<>();
	private int lineX, lineW, bottomLineY;
	/** Reset to default was clicked: it asks "Are you sure?" with Yes / No */
	private boolean confirmingReset = false;

	/** hoverBoxes: the Hover boxes setting as it is on Home right now (even before Done). */
	public StageSettingsScreen(Screen back, boolean hoverBoxes) {
		super(Component.literal("Preview on stage settings"));
		this.back = back;
		this.hoverBoxes = hoverBoxes;
		ModConfig c = ModConfig.get();
		time = c.previewTime;
		weather = c.previewWeather;
		crosshair = c.previewHideCrosshair;
		chat = c.previewHideChat;
		quality = c.previewStageHighQuality;
		flatSound = c.previewFlatSound;
		distance = c.previewDistance;
		circleSpeed = c.previewCircleSpeed;
		angle = c.previewAngle;
	}

	private static void set(PreviewTime time, PreviewWeather weather, boolean flatSound, boolean crosshair, boolean quality, int distance, int circleSpeed, PreviewAngle angle, boolean chat) {
		ModConfig c = ModConfig.get();
		c.previewHideChat = chat;
		c.previewTime = time;
		c.previewWeather = weather;
		c.previewHideCrosshair = crosshair;
		c.previewStageHighQuality = quality;
		c.previewFlatSound = flatSound;
		c.previewDistance = distance;
		c.previewCircleSpeed = circleSpeed;
		c.previewAngle = angle;
	}

	@Override
	protected void init() {
		int col = 150, cx = this.width / 2, x1 = cx - col - 2, x2 = cx + 2;
		int y = Math.max(40, this.height / 2 - 70);
		sections.clear();
		lineX = x1;
		lineW = 2 * col + 4;
		y = StageSettings.add(w -> this.addRenderableWidget(w), (title, sy) -> sections.add(new Object[]{title, sy}),
				x1, x2, col, y, this::rebuildWidgets);
		bottomLineY = y + 4;
		y += 12;
		// Done | Reset to default | Cancel (a line above them)
		int bw = (2 * col + 4 - 8) / 3;
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> {
			ModConfig.save();
			Screens.open(back);
		}).bounds(x1, y, bw, 20).build());
		Button reset = this.addRenderableWidget(Button.builder(Component.literal(confirmingReset ? "Are you sure?" : "Reset to default"), b -> {
			confirmingReset = true;
			this.rebuildWidgets();
		}).bounds(x1 + bw + 4, y, bw, 20).build());
		reset.active = !confirmingReset;
		if (confirmingReset) { // Yes / No under it
			int cxb = x1 + bw + 4 + bw / 2;
			this.addRenderableWidget(Button.builder(Component.literal("Yes").withStyle(net.minecraft.ChatFormatting.RED), b -> {
				ModConfig d = new ModConfig();
				set(d.previewTime, d.previewWeather, d.previewFlatSound, d.previewHideCrosshair, d.previewStageHighQuality, d.previewDistance, d.previewCircleSpeed, d.previewAngle, d.previewHideChat);
				confirmingReset = false;
				this.rebuildWidgets();
			}).bounds(cxb - 38, y + 24, 36, 20).build());
			this.addRenderableWidget(Button.builder(Component.literal("No"), b -> {
				confirmingReset = false;
				this.rebuildWidgets();
			}).bounds(cxb + 2, y + 24, 36, 20).build());
		}
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> this.onClose())
				.bounds(x1 + 2 * (bw + 4), y, 2 * col + 4 - 2 * (bw + 4), 20).build());
		if (!hoverBoxes) {
			for (var child : this.children()) if (child instanceof net.minecraft.client.gui.components.AbstractWidget w) w.setTooltip(null);
		}
	}

	/** Cancel / Esc: back to how it was when this screen opened. */
	@Override
	public void onClose() {
		set(time, weather, flatSound, crosshair, quality, distance, circleSpeed, angle, chat);
		Screens.open(back);
	}

	//? if >=26.4 {
	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		draw(new Gfx(graphics));
	}
	//?}
	//? if >=26.1 <26.4 {
	/*@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		draw(new Gfx(graphics));
	}
	*///?}
	//? if <26.1 {
	/*@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		super.render(graphics, mouseX, mouseY, delta);
		draw(new Gfx(graphics));
	}
	*///?}

	private void draw(Gfx g) {
		int y = Math.max(40, this.height / 2 - 70);
		g.centeredText(this.font, this.title, this.width / 2, y - 30, 0xFFFFFFFF);
		g.centeredText(this.font, Component.literal("How Preview on stage is filmed."), this.width / 2, y - 16, 0xFFA0A0A0);
		// sections like the other tabs: a line (not above the first one) and the gold name
		for (int i = 0; i < sections.size(); i++) {
			int sy = (int) sections.get(i)[1];
			if (i > 0) g.footerSeparator(lineX, sy - 4, lineW);
			g.text(this.font, Component.literal((String) sections.get(i)[0]), lineX, sy, 0xFFFFAA00);
		}
		g.footerSeparator(lineX, bottomLineY, lineW);
	}
}
