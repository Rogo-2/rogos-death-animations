package rogo.deathanimations.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Opening screens works differently in old and new Minecraft. */
public final class Screens {
	private Screens() {
	}

	public static void open(Screen screen) {
		//? if >=26.1 {
		Minecraft.getInstance().gui.setScreen(screen);
		//?} else {
		/*Minecraft.getInstance().setScreen(screen);
		*///?}
	}
}
