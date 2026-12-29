package rogo.deathanimations.client;

import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.network.chat.Component;

import java.util.function.Function;

/**
 * Cycle buttons: before 1.21.11 the starting value was set separately. Same buttons on every version.
 * Old Minecraft looks the starting value up in the list of choices when you set it, so it has to come after the list,
 * or the button shows the right value but clicks on from the first choice (stuck on Default -> Custom -> Custom...).
 */
public final class Cycle {
	private Cycle() {
	}

	public static <T> CycleButton.Builder<T> builder(Function<T, Component> label, T initial) {
		//? if >=1.21.11 {
		return CycleButton.builder(label, initial);
		//?} else {
		/*return new OldBuilder<>(label, initial);
		*///?}
	}

	public static CycleButton.Builder<Boolean> booleanBuilder(Component on, Component off, boolean initial) {
		//? if >=1.21.11 {
		return CycleButton.booleanBuilder(on, off, initial);
		//?} else {
		/*return CycleButton.booleanBuilder(on, off).withInitialValue(initial);
		*///?}
	}

	//? if <1.21.11 {
	/*private static final class OldBuilder<T> extends CycleButton.Builder<T> {
		private final T initial;

		OldBuilder(Function<T, Component> label, T initial) {
			super(label);
			this.initial = initial;
			withInitialValue(initial);
		}

		@Override
		public CycleButton.Builder<T> withValues(CycleButton.ValueListSupplier<T> values) {
			super.withValues(values);
			return withInitialValue(initial); // now the choices are there, the starting value can be found among them
		}
	}
	*///?}
}
