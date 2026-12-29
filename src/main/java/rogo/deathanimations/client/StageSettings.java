package rogo.deathanimations.client;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

/** The "Preview on stage" settings, used on the Home tab and in the Stage settings screen. Saved right away. */
public final class StageSettings {
	private static final int ROW = 24;

	private StageSettings() {
	}

	private static Tooltip tip(String text) {
		return Tooltip.create(Component.literal(text.replace("\n", "\n\n")));
	}

	/**
	 * Adds the stage widgets in two sections, Camera and Stage, two columns (x1 and x2, col wide) from y.
	 * section(title, y) is called where a section starts (the screen draws the line and the gold name). Returns the y under them.
	 */
	public static int add(Consumer<AbstractWidget> add, java.util.function.BiConsumer<String, Integer> section,
						  int x1, int x2, int col, int y, Runnable rebuild) {
		ModConfig config = ModConfig.get();

		// ---- Camera: Angle | Distance, then Circle speed under Distance (only for Circle)
		section.accept("Camera", y);
		y += 12;
		CycleButton<PreviewAngle> angle = Cycle.builder((PreviewAngle a) -> Component.literal(a.label), config.previewAngle)
				.withValues(PreviewAngle.values())
				.create(x1, y, col, 20, Component.literal("Angle"), (button, value) -> {
					config.previewAngle = value;
					rebuild.run(); // Circle speed only shows for Circle
				});
		angle.setTooltip(tip("Where the camera watches from: front, side, above, or circling around."));
		add.accept(angle);
		ValueSlider distance = new ValueSlider(x2, y, col, 20, "Distance", 2, 12, 1,
				v -> v + " blocks", () -> config.previewDistance, v -> config.previewDistance = v, () -> {
		});
		distance.setTooltip(tip("How far the camera is from the body."));
		add.accept(distance);
		y += ROW;
		if (config.previewAngle == PreviewAngle.CIRCLE) {
			ValueSlider circle = new ValueSlider(x2, y, col, 20, "Circle speed", 10, 120, 10,
					v -> v + "°/s", () -> config.previewCircleSpeed, v -> config.previewCircleSpeed = v, () -> {
			});
			circle.setTooltip(tip("How fast the camera circles around the body."));
			add.accept(circle);
			y += ROW;
		}

		// ---- Stage: Time | Quality, then Crosshair
		y += 4;
		section.accept("Stage", y);
		y += 12;
		CycleButton<PreviewTime> time = Cycle.builder((PreviewTime t) -> Component.literal(t.label), config.previewTime)
				.withValues(PreviewTime.values())
				.create(x1, y, col, 20, Component.literal("Time"), (button, value) -> config.previewTime = value);
		time.setTooltip(tip("Time of day during previews, only on your screen. Doesn't change your real time.\nSame as world: shows your real time.\nOnly works while you're in the Overworld."));
		add.accept(time);
		CycleButton<PreviewWeather> weather = Cycle.builder((PreviewWeather w) -> Component.literal(w.label), config.previewWeather)
				.withValues(PreviewWeather.values())
				.create(x2, y, col, 20, Component.literal("Weather"), (button, value) -> config.previewWeather = value);
		weather.setTooltip(tip("Weather during previews, only on your screen. Doesn't change your real weather.\nSame as world: shows your real weather.\nRain only shows where it can rain (not in deserts, snow in cold places)."));
		add.accept(weather);
		y += ROW;
		CycleButton<Boolean> crosshair = Cycle.booleanBuilder(Component.literal("Hidden"), Component.literal("Shown"), config.previewHideCrosshair)
				.create(x1, y, col, 20, Component.literal("Crosshair"), (button, value) -> config.previewHideCrosshair = value);
		crosshair.setTooltip(tip("Hides your crosshair while a preview plays, so it's not in the middle of the shot."));
		add.accept(crosshair);
		CycleButton<Boolean> chat = Cycle.booleanBuilder(Component.literal("Hidden"), Component.literal("Shown"), config.previewHideChat)
				.create(x2, y, col, 20, Component.literal("Chat"), (button, value) -> config.previewHideChat = value);
		chat.setTooltip(tip("Hides the chat while a preview plays."));
		add.accept(chat);
		y += ROW;
		CycleButton<Boolean> quality = Cycle.booleanBuilder(Component.literal("High"), Component.literal("Low"), config.previewStageHighQuality)
				.create(x1, y, col, 20, Component.literal("Quality"), (button, value) -> config.previewStageHighQuality = value);
		quality.setTooltip(tip("High: the grass floor looks smooth everywhere.\nLow: fewer floor tiles, for slower computers."));
		add.accept(quality);
		CycleButton<Boolean> sound = Cycle.booleanBuilder(Component.literal("Off"), Component.literal("On"), config.previewFlatSound)
				.create(x2, y, col, 20, Component.literal("Sound by distance"), (button, value) -> config.previewFlatSound = value);
		sound.setTooltip(tip("Off: sounds on the stage are just as loud as in Preview in box, wherever the camera is.\n"
				+ "On: sounds get quieter the further the camera is from the body, like a real kill in game. "
				+ "With a far camera, the stage then sounds quieter than the box."));
		add.accept(sound);
		return y + ROW;
	}
}
