package rogo.deathanimations.client;

import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;

import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;

/** A slider for a whole number with steps, like "Amount: 150%". */
public class ValueSlider extends AbstractSliderButton {
	private final String label;
	private final int min;
	private final int max;
	private final int step;
	private final IntFunction<String> format;
	private final IntConsumer setter;
	private final Runnable onChange;

	public ValueSlider(int x, int y, int width, int height, String label, int min, int max, int step,
					   IntFunction<String> format, IntSupplier getter, IntConsumer setter, Runnable onChange) {
		super(x, y, width, height, Component.empty(), (double) (getter.getAsInt() - min) / (max - min));
		this.label = label;
		this.min = min;
		this.max = max;
		this.step = step;
		this.format = format;
		this.setter = setter;
		this.onChange = onChange;
		this.updateMessage();
	}

	private int current() {
		int steps = (max - min) / step;
		return min + (int) Math.round(this.value * steps) * step;
	}

	@Override
	protected void updateMessage() {
		this.setMessage(Component.literal(label + ": " + format.apply(current())));
	}

	@Override
	protected void applyValue() {
		setter.accept(current());
		onChange.run();
	}
}
