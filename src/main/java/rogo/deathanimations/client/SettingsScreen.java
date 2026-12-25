package rogo.deathanimations.client;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
//? if >=26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?} else {
/*import net.minecraft.client.gui.GuiGraphics;
*///?}

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** First, simple settings screen. The tabbed design comes later. */
public class SettingsScreen extends Screen {
	private static final int WHITE = 0xFFFFFFFF;
	private static final int GREY = 0xFFA0A0A0;
	private static final int GOLD = 0xFFFFAA00;
	private static final int WIDTH = 320;
	private static final int STYLE_WIDTH = 106;
	private static final int MOTION_WIDTH = 100;
	private static final int SLIDER_WIDTH = 106;
	private static final int BLOCK_HEIGHT = 36;
	private static final Component HINT = Component.literal("My kills = players you hit or blew up just before they died");

	private record Label(Component text, int x, int y) {
	}

	private final Screen lastScreen;
	private boolean pendingEnabled;
	private EffectColor pendingColor;
	private final Map<Target, ModConfig.TargetSettings> pending = new EnumMap<>(Target.class);
	private final List<Label> labels = new ArrayList<>();

	public SettingsScreen(Screen lastScreen) {
		super(Component.literal("Rogo's Death Animations"));
		this.lastScreen = lastScreen;
		ModConfig config = ModConfig.get();
		this.pendingEnabled = config.enabled;
		this.pendingColor = config.effectColor;
		for (Target target : Target.values()) pending.put(target, config.settingsFor(target).copy());
	}

	@Override
	protected void init() {
		labels.clear();
		int left = this.width / 2 - WIDTH / 2;
		int y = 32;

		this.addRenderableWidget(CycleButton.onOffBuilder(pendingEnabled)
				.create(left, y, WIDTH / 2 - 2, 20, Component.literal("Mod enabled"), (button, value) -> pendingEnabled = value));
		this.addRenderableWidget(CycleButton.builder((EffectColor color) -> Component.literal(color.label), pendingColor)
				.withValues(EffectColor.values())
				.create(left + WIDTH / 2 + 2, y, WIDTH / 2 - 2, 20, Component.literal("Colour"), (button, value) -> pendingColor = value));
		y += 28;

		for (Target target : Target.values()) {
			ModConfig.TargetSettings settings = pending.get(target);
			labels.add(new Label(Component.literal(target.label), left, y));
			int rowY = y + 11;
			int x = left;

			this.addRenderableWidget(CycleButton.builder((DeathStyle style) -> Component.literal(style.label), settings.style)
					.withValues(DeathStyle.values())
					.displayOnlyValue()
					.create(x, rowY, STYLE_WIDTH, 20, Component.literal(target.label + " style"), (button, value) -> {
						settings.style = value;
						this.rebuildWidgets(); // None has no motion or duration
					}));
			x += STYLE_WIDTH + 4;

			boolean hasBody = !settings.style.hidesBody;

			CycleButton<Boolean> motion = this.addRenderableWidget(CycleButton.builder(
							(Boolean inPlace) -> Component.literal(inPlace ? "Stop in place" : "Keep moving"), settings.stopInPlace)
					.withValues(true, false)
					.displayOnlyValue()
					.create(x, rowY, MOTION_WIDTH, 20, Component.literal(target.label + " motion"),
							(button, value) -> settings.stopInPlace = value));
			motion.active = hasBody;
			x += MOTION_WIDTH + 4;

			DurationSlider slider = this.addRenderableWidget(new DurationSlider(x, rowY, SLIDER_WIDTH, 20, settings));
			slider.active = hasBody;

			y += BLOCK_HEIGHT;
		}

		this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> {
			ModConfig config = ModConfig.get();
			config.enabled = pendingEnabled;
			config.effectColor = pendingColor;
			config.targets.putAll(pending);
			ModConfig.save();
			this.onClose();
		}).bounds(this.width / 2 - 154, this.height - 28, 150, 20).build());
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, button -> this.onClose())
				.bounds(this.width / 2 + 4, this.height - 28, 150, 20).build());
	}

	private int hintY() {
		return 60 + Target.values().length * BLOCK_HEIGHT + 2;
	}

	@Override
	public void onClose() {
		Screens.open(this.lastScreen);
	}

	//? if >=26.1 {
	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		graphics.centeredText(this.font, this.title, this.width / 2, 12, WHITE);
		for (Label label : labels) graphics.text(this.font, label.text(), label.x(), label.y(), GOLD);
		graphics.centeredText(this.font, HINT, this.width / 2, hintY(), GREY);
	}
	//?} else {
	/*@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		super.render(graphics, mouseX, mouseY, delta);
		graphics.drawCenteredString(this.font, this.title, this.width / 2, 12, WHITE);
		for (Label label : labels) graphics.drawString(this.font, label.text(), label.x(), label.y(), GOLD);
		graphics.drawCenteredString(this.font, HINT, this.width / 2, hintY(), GREY);
	}
	*///?}
}
