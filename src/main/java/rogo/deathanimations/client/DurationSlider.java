package rogo.deathanimations.client;

import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/** Slider from 0.25 to 5 seconds, in steps of 0.25 seconds. */
public class DurationSlider extends AbstractSliderButton {
	private static final int STEPS = (ModConfig.MAX_DURATION_TICKS - ModConfig.MIN_DURATION_TICKS) / ModConfig.DURATION_STEP_TICKS;

	private final ModConfig.TargetSettings settings;

	public DurationSlider(int x, int y, int width, int height, ModConfig.TargetSettings settings) {
		super(x, y, width, height, Component.empty(), toValue(settings.durationTicks));
		this.settings = settings;
		this.updateMessage();
	}

	private static double toValue(int ticks) {
		return (double) (ticks - ModConfig.MIN_DURATION_TICKS) / (ModConfig.MAX_DURATION_TICKS - ModConfig.MIN_DURATION_TICKS);
	}

	private int ticks() {
		int step = (int) Math.round(this.value * STEPS);
		return ModConfig.MIN_DURATION_TICKS + step * ModConfig.DURATION_STEP_TICKS;
	}

	@Override
	protected void updateMessage() {
		this.setMessage(Component.literal(String.format(Locale.ROOT, "%.2fs", ticks() / 20.0)));
	}

	@Override
	protected void applyValue() {
		settings.durationTicks = ticks();
	}
}
