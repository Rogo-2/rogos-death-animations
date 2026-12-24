package rogo.deathanimations.client;

import net.fabricmc.api.ClientModInitializer;
import rogo.deathanimations.DeathAnimations;

public class DeathAnimationsClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		DeathAnimations.LOGGER.info("Rogo's Death Animations loaded");
	}
}
