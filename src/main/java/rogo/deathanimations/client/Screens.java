package rogo.deathanimations.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Opening screens works differently in old and new Minecraft. */
public final class Screens {
	private Screens() {
	}

	/** The screen that's open right now, or null in game. */
	public static Screen current() {
		//? if >=26.1 {
		return Minecraft.getInstance().gui.screen();
		//?} else {
		/*return Minecraft.getInstance().screen;
		*///?}
	}

	public static void open(Screen screen) {
		//? if >=26.1 {
		Minecraft.getInstance().gui.setScreen(screen);
		//?} else {
		/*Minecraft.getInstance().setScreen(screen);
		*///?}
	}
}
