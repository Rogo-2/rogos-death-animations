package rogo.deathanimations.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.List;

/** Swaps Minecraft's death screen for ours (when turned on) and starts the death camera. */
public final class OwnDeath {
	/**
	 * When the Cinematic death screen respawns you (auto) or shows its buttons: your time, but never before
	 * your death effect is done. Respawning removes your body, which used to cut long effects (like Launch) short.
	 */
	public static int cinematicDelayTicks(ModConfig.OwnDeathSettings own, ModConfig.TargetSettings effect) {
		int effectTicks = effect.style.hidesBody ? 20 : effect.durationTicks + 5; // + a moment for the end burst
		return Math.max(own.buttonDelayTicks, effectTicks);
	}

	private static OwnDeathScreen current;
	/** Entities the server told us to forget while you were dead: we keep them, frozen, until you respawn. */
	private static final List<Entity> frozen = new ArrayList<>();
	private static boolean removing = false;
	private static int blackAfterRespawn = 0;
	/** what the server wanted when you died: true = instant respawn (no death screen) */
	private static boolean serverInstant = false;

	public static void rememberServerInstantRespawn(boolean instant) {
		serverInstant = instant;
	}

	public static boolean serverWantsInstantRespawn() {
		return serverInstant;
	}

	private OwnDeath() {
	}

	/** Called for every screen Minecraft opens. */
	public static Screen replaceScreen(Screen screen) {
		if (!(screen instanceof DeathScreen deathScreen)) return screen;
		ModConfig config = ModConfig.get();
		if (!config.activeHere()) return screen;

		if (current != null && DeathCamera.sameDeath()) {
			// the same death (e.g. you clicked "Title screen" and then "No"): back to our screen, buttons ready
			current.showButtonsNow();
			return current;
		}

		OwnDeathScreen ours = new OwnDeathScreen(deathScreen);
		if (!DeathCamera.sameDeath()) DeathCamera.start(ours.cause());
		if (!config.ownDeath.customScreen) {
			current = null;
			return screen; // keep Minecraft's screen, but the camera still works
		}
		current = ours;
		return ours;
	}

	public static void clear() {
		current = null;
	}

	/** Every tick. */
	public static void tick() {
		DeathCamera.tick();
		// safety net: if Minecraft put its own death screen back up during this death, swap ours back in
		if (current != null && DeathCamera.sameDeath() && Screens.current() instanceof DeathScreen) Screens.open(current);
		if (current != null && !DeathCamera.sameDeath()) {
			// you've respawned: now our screen can close without Minecraft's death screen popping up
			if (Screens.current() == current) Screens.open(null);
			current = null;
		}
		// black screen from respawning: fade back in once you're in the game at your spawn point
		if (ScreenFade.isBlack() && !DeathCamera.sameDeath() && !WorldPreview.isActive() && Screens.current() == null) {
			if (++blackAfterRespawn >= 3) {
				ScreenFade.fadeIn(ModConfig.get().ownDeath.fadeInTicks);
				blackAfterRespawn = 0;
			}
		} else {
			blackAfterRespawn = 0;
		}
		if (!frozen.isEmpty() && !DeathCamera.sameDeath()) unfreeze();
	}

	/**
	 * A second after you die the server takes your body out of the world, and your game is told to forget
	 * every entity around you. Instead they stay where they were, frozen (nothing new is sent for them).
	 * Returns true if the entity was kept.
	 */
	public static boolean freezeInsteadOfRemove(Entity entity) {
		Minecraft mc = Minecraft.getInstance();
		if (removing || entity == null || entity == mc.player || !ModConfig.get().activeHere() || !DeathCamera.sameDeath()) return false;
		frozen.add(entity);
		return true;
	}

	/**
	 * The server sends an entity again (after you respawn): remove our frozen copy of it first,
	 * so Minecraft doesn't have the same entity twice ("Duplicate entity UUID" in the log).
	 */
	public static void replaceFrozen(Entity incoming) {
		if (frozen.isEmpty() || incoming == null) return;
		Minecraft mc = Minecraft.getInstance();
		removing = true;
		try {
			for (java.util.Iterator<Entity> it = frozen.iterator(); it.hasNext(); ) {
				Entity old = it.next();
				if (old != incoming && old.getUUID().equals(incoming.getUUID())) {
					if (mc.level != null && mc.level.getEntity(old.getId()) == old) {
						mc.level.removeEntity(old.getId(), Entity.RemovalReason.DISCARDED);
					}
					it.remove();
				}
			}
		} finally {
			removing = false;
		}
	}

	/** After you respawn: really remove what we kept (unless the server already sent it again). */
	private static void unfreeze() {
		Minecraft mc = Minecraft.getInstance();
		removing = true;
		try {
			for (Entity entity : frozen) {
				if (mc.level != null && mc.level.getEntity(entity.getId()) == entity) {
					mc.level.removeEntity(entity.getId(), Entity.RemovalReason.DISCARDED);
				}
			}
		} finally {
			removing = false;
			frozen.clear();
		}
	}
}
