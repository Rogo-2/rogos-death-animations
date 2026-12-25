package rogo.deathanimations.client;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.phys.AABB;

import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * "In world" preview: closes the settings, puts a body a few blocks in front of you (only on your screen,
 * nobody else sees it), lets it die with the real effects, then opens the settings again.
 */
public final class WorldPreview {
	private static final int KILL_AT = 12;   // ticks standing before it dies
	private static final int AFTER = 30;     // ticks after the effect before the settings come back

	private static LivingEntity dummy;
	private static ModConfig.TargetSettings settings;
	private static Screen returnTo;
	private static int ticks;
	private static int endAt;
	private static boolean removing = false;
	private static int nextId = -2_000_000;
	/** every sound the preview can make, so stopping it early also silences it */
	private static final Set<Identifier> sounds = new HashSet<>();

	private WorldPreview() {
	}

	/** The settings for the preview body, or null if this isn't it. */
	public static ModConfig.TargetSettings settingsFor(Entity entity) {
		return dummy != null && entity == dummy ? settings : null;
	}

	public static boolean isRemoving() {
		return removing;
	}

	public static void start(ModConfig.TargetSettings previewSettings, boolean zombie, Screen settingsScreen) {
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		LocalPlayer player = mc.player;
		if (level == null || player == null) return;
		cleanUp(); // never mix in anything left from a preview you stopped early

		// a spot in front of you, standing on the ground
		double distance = Math.max(2.5, Math.min(10.0, 4.5 * 100.0 / ModConfig.get().previewZoom));
		float yaw = player.getYRot();
		double x = player.getX() - Math.sin(Math.toRadians(yaw)) * distance;
		double z = player.getZ() + Math.cos(Math.toRadians(yaw)) * distance;
		double y = findGround(level, x, player.getY(), z);

		LivingEntity body;
		if (zombie) {
			body = new Zombie(level);
		} else {
			PlayerSkin skin = player.getSkin();
			body = new RemotePlayer(level, new GameProfile(UUID.randomUUID(), player.getName().getString())) {
				{
					getEntityData().set(DATA_PLAYER_MODE_CUSTOMISATION, (byte) 0x7F); // show hat, jacket, sleeves...
				}

				@Override
				public PlayerSkin getSkin() {
					return skin; // your own skin
				}
			};
		}
		body.setId(nextId--);
		float faceYou = yaw + 180F;
		body.snapTo(x, y, z, faceYou, 0F);
		body.setYHeadRot(faceYou);
		body.yBodyRot = faceYou;
		body.yBodyRotO = faceYou;
		level.addEntity(body);

		dummy = body;
		settings = previewSettings.copy();
		sounds.clear();
		for (EffectRecipe.Sound sound : EffectRecipe.start(settings).sounds()) sounds.add(sound.event().location());
		for (EffectRecipe.Sound sound : EffectRecipe.end(settings).sounds()) sounds.add(sound.event().location());
		sounds.add(SoundEvents.LIGHTNING_BOLT_THUNDER.location());
		sounds.add(SoundEvents.LIGHTNING_BOLT_IMPACT.location());
		sounds.add(SoundEvents.PLAYER_DEATH.location());
		sounds.add(SoundEvents.ZOMBIE_DEATH.location());
		returnTo = settingsScreen;
		ticks = 0;
		int effectTicks = settings.style.hidesBody ? 20 : settings.durationTicks;
		endAt = KILL_AT + effectTicks + AFTER;
		Screens.open(null);
	}

	/** Every tick. */
	public static void tick() {
		if (dummy == null) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || dummy.level() != mc.level) {
			dummy = null;
			returnTo = null;
			return;
		}
		ticks++;

		if (ticks == KILL_AT) {
			dummy.hurtTime = 10;   // red flash, like a real hit
			dummy.setHealth(0F);   // starts dying: the mod's normal death code takes over from here
			if (settings.soundMode != SoundMode.OFF) {
				boolean zombie = dummy instanceof Zombie;
				mc.level.playLocalSound(dummy.getX(), dummy.getY(), dummy.getZ(),
						zombie ? SoundEvents.ZOMBIE_DEATH : SoundEvents.PLAYER_DEATH,
						zombie ? SoundSource.HOSTILE : SoundSource.PLAYERS, 1F, 1F, false);
			}
		}

		// done, or you pressed Esc / opened something: back to the settings
		boolean somethingOpened = ticks > 2 && Screens.current() != null;
		if (ticks >= endAt || somethingOpened) {
			cleanUp();
			Screen back = returnTo;
			returnTo = null;
			if (back != null) Screens.open(back);
		}
	}

	/** Removes the body, the particles and the mod's lightning, so the next preview starts clean. */
	private static void cleanUp() {
		Minecraft mc = Minecraft.getInstance();
		removeDummy();
		for (Identifier sound : sounds) mc.getSoundManager().stop(sound, null);
		sounds.clear();
		if (mc.level == null) return;
		mc.particleEngine.clearParticles();
		List<Integer> bolts = new ArrayList<>();
		for (Entity entity : mc.level.entitiesForRendering()) {
			if (entity instanceof LightningBolt && DeathEffects.isOurBolt(entity.getId())) bolts.add(entity.getId());
		}
		for (int id : bolts) mc.level.removeEntity(id, Entity.RemovalReason.DISCARDED);
	}

	private static void removeDummy() {
		Minecraft mc = Minecraft.getInstance();
		if (dummy != null && mc.level != null) {
			removing = true;
			try {
				mc.level.removeEntity(dummy.getId(), Entity.RemovalReason.DISCARDED);
			} finally {
				removing = false;
			}
		}
		dummy = null;
	}

	/** The first free spot with solid ground under it, near the given height. */
	private static double findGround(ClientLevel level, double x, double startY, double z) {
		int top = (int) Math.floor(startY) + 3;
		for (int y = top; y > top - 10; y--) {
			BlockPos below = BlockPos.containing(x, y - 1, z);
			boolean solidBelow = !level.getBlockState(below).getCollisionShape(level, below).isEmpty();
			boolean free = level.noCollision(new AABB(x - 0.3, y, z - 0.3, x + 0.3, y + 1.8, z + 0.3));
			if (solidBelow && free) return y;
		}
		return startY;
	}
}
