package rogo.deathanimations.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import rogo.deathanimations.DeathAnimations;
//? if >=26.1 {
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
//?} else {
/*import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
*///?}

public class DeathAnimationsClient implements ClientModInitializer {
	/** The chat closes right after a command, so the settings open one tick later. */
	private static boolean openSettings = false;

	@Override
	public void onInitializeClient() {
		ModConfig.load();
		MySounds.build(); // your own sounds, ready before Minecraft loads its resources

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			KillTracker.tick();
			FrozenPoses.tick();
			Corpses.tick();
			WorldPreview.tick();
			OwnDeath.tick();
			ScreenFade.tick();
			ScreenEffects.tick();
			if (openSettings) {
				openSettings = false;
				Screens.open(new SettingsScreen(null));
			}
		});

		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> dispatcher.register(
				//? if >=26.1 {
				ClientCommands.literal("deathanimations")
				//?} else {
				/*ClientCommandManager.literal("deathanimations")
				*///?}
						.executes(context -> {
							openSettings = true;
							return 1;
						})));

		DeathAnimations.LOGGER.info("Rogo's Death Animations loaded");
	}
}
