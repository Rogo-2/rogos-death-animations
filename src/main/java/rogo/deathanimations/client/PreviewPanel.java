package rogo.deathanimations.client;

import net.minecraft.client.Minecraft;
//? if >=1.21.9 {
/*import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.data.AtlasIds;
*///?} else {
import net.minecraft.client.renderer.entity.state.PlayerRenderState;
//?}
import net.minecraft.client.renderer.entity.state.LightningBoltRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.ZombieRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import org.joml.Quaternionf;
import org.joml.Vector3f;
//? if >=26.2 {
/*import net.minecraft.core.Holder;
import net.minecraft.world.entity.EntityTypes;
*///?} else {
import net.minecraft.world.entity.EntityType;
//?}

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * The live preview in the settings: a player (or zombie) standing in a box, dying with the chosen settings,
 * over and over. The particles are drawn by hand, because real game particles only exist in a world.
 */
public final class PreviewPanel {
	private static final int IDLE_TICKS = 6;    // standing alive before dying
	private static final int AFTER_TICKS = 20;  // pause after, before it goes back to standing
	private static final int LIGHTNING_TICKS = 8;
	private static final int FULL_BRIGHT = 15728880;

	private static final class Particle {
		EffectRecipe.Kind kind;
		double x, y, vx, vy; // blocks, relative to the body's feet
		int age, life, color;
		float size;          // blocks
		double time = 1;     // Speed: 2 = the same path in half the time
	}

	private final ModConfig.TargetSettings settings;
	private final boolean zombie;
	private final Random random = new Random();
	private final List<Particle> particles = new ArrayList<>();
	private long startNanos = System.nanoTime();
	private int lastTick = -1;
	private boolean soundsThisLoop = false;
	private boolean playing = false;
	/** degrees you turned the model by dragging */
	private float turn = 0F;

	public void addTurn(double degrees) {
		turn = (float) ((turn + degrees) % 360.0);
	}
	private int lightningUntil = -1;
	private long boltSeed = 0L;

	public PreviewPanel(ModConfig.TargetSettings settings, boolean zombie) {
		this.settings = settings;
		this.zombie = zombie;
	}

	/**
	 * true = play the animation once, with sound (the Preview button).
	 * false = stop and just stand there (when a setting changes).
	 */
	public void restart(boolean play) {
		startNanos = System.nanoTime();
		lastTick = -1;
		particles.clear();
		lightningUntil = -1;
		stopBoxSounds(); // pressing Preview again cuts the sounds of the last run
		soundsThisLoop = play;
		playing = play;
	}

	private float timeTicks() {
		return (System.nanoTime() - startNanos) / 50_000_000F; // 20 ticks per second
	}

	private int deathEndTick() {
		return IDLE_TICKS + (settings.style.hidesBody ? 0 : settings.durationTicks);
	}

	private int loopLength() {
		return deathEndTick() + AFTER_TICKS + (settings.style.hidesBody ? 20 : 0) + EffectRecipe.slowParticleExtra(settings);
	}

	private float bodyHeight() {
		return zombie ? 1.95F : 1.8F;
	}

	// ------------------------------------------------------------ simulation

	private void tickTo(int tick) {
		while (lastTick < tick) {
			lastTick++;
			if (lastTick == IDLE_TICKS) onStart();
			if (lastTick == deathEndTick() && !settings.style.hidesBody) onEnd();
			if (settings.style == DeathStyle.LAUNCH && lastTick > IDLE_TICKS && lastTick < deathEndTick()) { // the trail
				float progress = (lastTick - IDLE_TICKS) / (float) settings.durationTicks;
				spawn(EffectRecipe.trail(settings), EffectRecipe.launchOffset(settings, progress));
			}
			for (Iterator<Particle> it = particles.iterator(); it.hasNext(); ) {
				Particle p = it.next();
				if (++p.age >= p.life) {
					it.remove();
					continue;
				}
				p.x += p.vx;
				p.y += p.vy;
				if (p.y < 0 && p.kind != EffectRecipe.Kind.EXPLOSION) { // the ground: particles land on it like in the game
					p.y = 0;
					p.vy = 0;
					p.vx *= 0.7;
					if (p.time < 1) p.life = Math.min(p.life, p.age + 20); // slowed down: lies on the ground a second, then goes
				}
				double[] fg = physics(p.kind);
				double friction = Math.pow(fg[0], p.time), gravity = fg[1] * p.time * p.time;
				p.vx *= friction;
				p.vy = p.vy * friction - gravity;
			}
		}
	}

	private void onStart() {
		EffectRecipe.Effect effect = EffectRecipe.start(settings);
		spawn(effect, bodyHeight() / 2);
		sounds(effect);
		if (soundsThisLoop && !DeathSounds.replacesVanillaSound(settings)) { // Vanilla (or a style without its own sound): Minecraft's death sound
			float volume = settings.soundVolume / 100F * ModConfig.master() / 100F;
			if (volume > 0F) playBox(zombie ? SoundEvents.ZOMBIE_DEATH : SoundEvents.PLAYER_DEATH, volume, 1F);
		}
		if (settings.style == DeathStyle.LIGHTNING) {
			lightningUntil = IDLE_TICKS + LIGHTNING_TICKS;
			boltSeed = random.nextLong(); // a new bolt shape every time
			float thunder = DeathSounds.thunderVolume(settings); // follows Style's sound and the Volume
			if (soundsThisLoop && thunder > 0F) {
				playBox(SoundEvents.LIGHTNING_BOLT_THUNDER, DeathSounds.THUNDER_LOUDNESS * thunder, 0.9F);
				playBox(SoundEvents.LIGHTNING_BOLT_IMPACT, 0.5F * thunder, 1.0F);
			}
		}
	}

	private void onEnd() {
		EffectRecipe.Effect effect = EffectRecipe.end(settings);
		double y = bodyHeight() / 2 + (settings.style == DeathStyle.LAUNCH ? EffectRecipe.launchOffset(settings, 1F) : 0);
		spawn(effect, y);
		sounds(effect);
		soundsThisLoop = false; // only the first loop after pressing Preview has sound
	}

	private void spawn(EffectRecipe.Effect effect, double centerY) {
		for (EffectRecipe.Burst burst : effect.bursts()) {
			for (int i = 0; i < burst.count(); i++) {
				double[] v = DeathEffects.randomDirection(burst.speed());
				Particle p = new Particle();
				p.kind = burst.kind();
				p.x = 0;
				p.y = centerY;
				// dust gets half speed in the world too (see DeathEffects), so it spreads the same here
				double factor = burst.kind() == EffectRecipe.Kind.DUST || burst.kind() == EffectRecipe.Kind.SPARK ? 0.5
						: burst.kind() == EffectRecipe.Kind.SHARD ? 0.7 : 1.0;
				p.vx = (v[0] + v[2] * 0.35) * factor; // a bit of the depth movement shows sideways
				p.vy = v[1] * factor;
				if (burst.kind() == EffectRecipe.Kind.SHARD) p.vy += 0.15;
				if (burst.kind() == EffectRecipe.Kind.EMBER) { // lava bits pick their own jump, like the real ones
					p.vx = (random.nextDouble() - 0.5) * 0.12;
					p.vy = 0.2 + random.nextDouble() * 0.15;
				}
				p.life = lifeFor(burst.kind());
				p.time = burst.time(); // Speed plays the same burst faster, like in the world
				double c = EffectRecipe.speedFactor(physics(burst.kind())[0], p.time); // same distance, faster
				p.vx *= c;
				p.vy *= c;
				p.life = Math.max(2, (int) Math.round(p.life / p.time));
				p.size = baseSize(burst.kind()) * burst.size();
				p.color = colorFor(burst.kind());
				if (burst.kind() == EffectRecipe.Kind.POOF) {
					p.x = (random.nextDouble() - 0.5) * 0.8;
					p.y = random.nextDouble() * bodyHeight();
				}
				particles.add(p);
			}
		}
	}

	private void sounds(EffectRecipe.Effect effect) {
		if (!soundsThisLoop) return;
		for (EffectRecipe.Sound sound : effect.sounds()) playBox(sound.event(), sound.volume(), sound.pitch());
	}

	/** the sounds this box is playing, so Preview again can stop them */
	private final List<SimpleSoundInstance> boxSounds = new ArrayList<>();

	/** Plays a box sound; over 100% it plays the same sound a few times at once (Minecraft caps one sound at 100%). */
	private void playBox(SoundEvent sound, float volume, float pitch) {
		DevLog.sound("box (" + settings.style + ")", sound, volume);
		float[] loud = EffectRecipe.loudness(volume);
		for (int i = 0; i < (int) loud[1]; i++) {
			SimpleSoundInstance instance = uiSound(sound, loud[0], pitch);
			boxSounds.add(instance);
			Minecraft.getInstance().getSoundManager().play(instance);
		}
	}

	private void stopBoxSounds() {
		for (SimpleSoundInstance instance : boxSounds) Minecraft.getInstance().getSoundManager().stop(instance);
		boxSounds.clear();
	}

	static void playUi(SoundEvent sound, float volume, float pitch) {
		Minecraft.getInstance().getSoundManager().play(uiSound(sound, volume, pitch));
	}

	private static SimpleSoundInstance lastListSound;

	/** For the sound list: stops the sound you clicked before, so only one plays at a time. */
	static void playOnly(SoundEvent sound, float volume, float pitch) {
		stopListSound();
		lastListSound = uiSound(sound, volume, pitch);
		Minecraft.getInstance().getSoundManager().play(lastListSound);
	}

	static void stopListSound() {
		if (lastListSound != null) Minecraft.getInstance().getSoundManager().stop(lastListSound);
		lastListSound = null;
	}

	static SimpleSoundInstance uiSound(SoundEvent sound, float volume, float pitch) {
		//? if >=26.4 {
		/*return SimpleSoundInstance.forUI(Holder.direct(sound), pitch, volume);
		*///?} else {
		return SimpleSoundInstance.forUI(sound, pitch, volume);
		//?}
	}

	/** {friction, gravity} per tick, roughly like the real particles */
	private static double[] physics(EffectRecipe.Kind kind) {
		return switch (kind) {
			case DUST, SPARK -> new double[]{0.96, 0.0};
			case CRIT -> new double[]{0.75, 0.02};
			case END_ROD -> new double[]{0.91, 0.0};
			case PORTAL -> new double[]{0.88, 0.0};
			case TOTEM -> new double[]{0.6, 0.05}; // the real totem particle: strong slow-down, falls
			case FIREWORK -> new double[]{0.91, 0.01};
			case EXPLOSION -> new double[]{0.0, 0.0};
			case POOF -> new double[]{0.9, -0.004}; // rises
			case SHARD -> new double[]{0.96, 0.03};   // falls like the real shards (gravity)
			case SMOKE -> new double[]{0.96, -0.006}; // drifts up
			case EMBER -> new double[]{0.98, 0.03};   // pops up, then falls
		};
	}

	private int lifeFor(EffectRecipe.Kind kind) {
		return switch (kind) {
			case DUST -> 20 + random.nextInt(18);
			case SPARK -> 24 + random.nextInt(20);
			case CRIT -> 10 + random.nextInt(6);
			case END_ROD -> 28 + random.nextInt(20);
			case PORTAL -> 20 + random.nextInt(10);
			case TOTEM -> 60 + random.nextInt(12); // as long as the real ones
			case FIREWORK -> 22 + random.nextInt(16);
			case EXPLOSION -> 10;
			case POOF -> 14 + random.nextInt(6);
			case SHARD -> 30 + random.nextInt(20);
			case SMOKE -> 30 + random.nextInt(16);
			case EMBER -> 16 + random.nextInt(14);
		};
	}

	private static float baseSize(EffectRecipe.Kind kind) {
		return switch (kind) {
			case DUST -> 0.22F;
			case SPARK -> 0.2F;
			case CRIT, END_ROD, PORTAL -> 0.2F;
			case FIREWORK -> 0.16F;
			case TOTEM -> 0.2F;
			case EXPLOSION -> 2.2F;
			case POOF -> 0.35F;
			case SHARD -> 0.22F;
			case SMOKE -> 0.45F;
			case EMBER -> 0.12F;
		};
	}

	/** The picture the real particle shows at this point of its life (they shrink / sparkle / fade). */
	private static String spriteName(EffectRecipe.Kind kind, float age) {
		int frame8 = Math.min(7, (int) (age * 8));
		return switch (kind) {
			case DUST, SPARK, POOF -> "generic_" + (7 - frame8);
			case PORTAL -> "generic_" + frame8;
			case END_ROD, TOTEM -> "glitter_" + (7 - frame8);
			case FIREWORK -> "spark_" + (7 - frame8);
			case CRIT -> "critical_hit";
			case EXPLOSION -> "explosion_" + Math.min(15, (int) (age * 16));
			case SHARD -> "generic_" + (7 - frame8);
			case SMOKE -> "big_smoke_" + Math.min(11, (int) (age * 12));
			case EMBER -> "lava";
		};
	}

	private static float zoom() {
		return ModConfig.get().previewZoom / 100F;
	}

	private int colorFor(EffectRecipe.Kind kind) {
		return switch (kind) {
			case DUST -> EffectColor.pick(settings, random);
			case SPARK -> EffectColor.lighten(EffectColor.pick(settings, random), 0.55F);
			case CRIT -> 0xFFF4D8;
			case END_ROD, FIREWORK -> 0xFFFFFF;
			case PORTAL -> 0xB060FF;
			case TOTEM -> settings.colorMode != ColorMode.AUTO ? EffectColor.pick(settings, random) // your colour
					: new int[]{0x8BE04A, 0xE6E24A, 0x55C846}[random.nextInt(3)];
			case EXPLOSION -> 0xE6E6E6;
			case POOF -> 0xE4E4E4;
			case SHARD -> EffectColor.pick(settings, random);
			case SMOKE -> 0x404040 + 0x101010 * random.nextInt(4);
			case EMBER -> 0xFFFFFF; // the lava sprite has its own colour
		};
	}

	// ------------------------------------------------------------ drawing

	public void render(Gfx g, int x1, int y1, int x2, int y2) {
		float time = playing ? timeTicks() : 0F;
		if (playing && time >= loopLength()) {
			// done: back to standing until Preview is pressed again
			restart(false);
			time = 0F;
		}
		if (playing) tickTo((int) time);

		// background: dark sky fading to a lighter ground
		g.gradient(x1, y1, x2, y2, 0xFF141820, 0xFF2A3140);
		int w = x2 - x1, h = y2 - y1;
		int centerX = x1 + w / 2;
		float pixelsPerBlock = h * 0.24F / 1.8F * zoom(); // at 100% the body is about a quarter of the box
		int feetY = y1 + Math.round(h * 0.74F);
		g.fill(x1, feetY, x2, y2, 0xFF2E3A2A); // ground
		g.fill(x1, feetY, x2, feetY + 1, 0xFF3F5238);

		g.clip(x1, y1, x2, y2);

		// lightning flash + bolt
		if (lastTick >= IDLE_TICKS && lastTick < lightningUntil) {
			float fade = 1F - (time - IDLE_TICKS) / LIGHTNING_TICKS;
			int flashAlpha = (int) (Math.max(0, fade) * 110);
			g.fill(x1, y1, x2, y2, (flashAlpha << 24) | 0xDDE6FF);
			int boltAge = lastTick - IDLE_TICKS;
			if (boltAge < 6 && boltAge != 2) drawBolt(g, x1, y1, x2, y2, feetY); // flickers like the real one
		}

		// the body
		float deathTime = time - IDLE_TICKS;
		boolean dead = deathTime >= 0;
		boolean bodyVisible = !dead || (!settings.style.hidesBody && time < deathEndTick());
		if (bodyVisible) {
			LivingEntityRenderState state = createState(time);
			StylePose.apply(state, settings, dead ? deathTime : 0F);
			double launch = settings.style == DeathStyle.LAUNCH && dead
					? EffectRecipe.launchOffset(settings, Math.min(1F, deathTime / settings.durationTicks)) : 0;
			// the model is centred on the box; move it down so the feet stand on the ground line, and up for Launch
			float offsetBlocks = (feetY - (y1 + h / 2F)) / pixelsPerBlock - bodyHeight() / 2F;
			Vector3f translation = new Vector3f(0F, bodyHeight() / 2F + offsetBlocks - (float) launch, 0F);
			Quaternionf rotation = new Quaternionf().rotateZ((float) Math.PI);
			Quaternionf camera = new Quaternionf().rotateX((float) Math.toRadians(-8));
			rotation.mul(camera);
			g.entity(state, pixelsPerBlock, translation, rotation, camera, x1, y1, x2, y2);
		}

		// particles: Minecraft's own particle pictures, animated the same way as in the game
		for (Particle p : particles) {
			float age = (float) p.age / p.life;
			float lifeLeft = 1F - age;
			int alpha = p.kind == EffectRecipe.Kind.END_ROD || p.kind == EffectRecipe.Kind.POOF
					? (int) (Math.min(1F, lifeLeft * 2F) * 255) : 255;
			int size = Math.max(2, Math.round(p.size * pixelsPerBlock));
			int px = centerX + (int) Math.round(p.x * pixelsPerBlock);
			int py = feetY - (int) Math.round(p.y * pixelsPerBlock);
			TextureAtlasSprite sprite = particleSprite(ResourceLocation.withDefaultNamespace(spriteName(p.kind, age)));
			g.sprite(sprite, px - size / 2, py - size / 2, size, size, (alpha << 24) | p.color);
		}

		g.endClip();

	}

	/** Draws Minecraft's own lightning bolt (the real model, not a drawing), smaller so the zigzag fits. */
	private void drawBolt(Gfx g, int x1, int y1, int x2, int y2, int feetY) {
		LightningBoltRenderState bolt = new LightningBoltRenderState();
		//? if >=26.2 {
		/*bolt.entityType = EntityTypes.LIGHTNING_BOLT;
		*///?}
		//? if >=1.21.5 <26.2 {
		/*bolt.entityType = EntityType.LIGHTNING_BOLT;
		*///?}
		//? if <1.21.5 {
		EntityRenderers.tag(bolt, EntityType.LIGHTNING_BOLT);
		//?}
		bolt.seed = boltSeed;
		// (before 1.21.9 the GUI draws entities full bright by itself)
		//? if >=1.21.9 {
		/*bolt.lightCoords = FULL_BRIGHT;
		*///?}
		float scale = (y2 - y1) / 16F * zoom(); // about 16 blocks of the bolt fit in the box at 100%
		float centerY = y1 + (y2 - y1) / 2F;
		Vector3f translation = new Vector3f(0F, (feetY - centerY) / scale, 0F); // bolt hits the ground at the feet
		Quaternionf rotation = new Quaternionf().rotateZ((float) Math.PI);
		Quaternionf camera = new Quaternionf().rotateX((float) Math.toRadians(-8));
		rotation.mul(camera);
		g.entity(bolt, scale, translation, rotation, camera, x1, y1, x2, y2);
	}

	/** One of Minecraft's particle pictures. */
	private static TextureAtlasSprite particleSprite(ResourceLocation id) {
		//? if >=1.21.9 {
		/*return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.PARTICLES).getSprite(id);
		*///?} else {
		return ((rogo.deathanimations.mixin.ParticleEngineInvoker) Minecraft.getInstance().particleEngine).rda$particleAtlas().getSprite(id);
		//?}
	}

	private LivingEntityRenderState createState(float time) {
		LivingEntityRenderState state;
		if (zombie) {
			ZombieRenderState z = new ZombieRenderState();
			//? if >=26.2 {
			/*z.entityType = EntityTypes.ZOMBIE;
			*///?}
			//? if >=1.21.5 <26.2 {
			/*z.entityType = EntityType.ZOMBIE;
			*///?}
			//? if <1.21.5 {
			EntityRenderers.tag(z, EntityType.ZOMBIE);
			//?}
			state = z;
		} else {
			//? if >=1.21.9 {
			/*AvatarRenderState p = new AvatarRenderState();
			*///?} else {
			PlayerRenderState p = new PlayerRenderState();
			//?}
			Minecraft mc = Minecraft.getInstance();
			p.skin = mc.player != null ? mc.player.getSkin() : DefaultPlayerSkin.getDefaultSkin();
			p.showHat = p.showJacket = p.showLeftPants = p.showRightPants = p.showLeftSleeve = p.showRightSleeve = true;
			state = p;
		}
		state.boundingBoxHeight = bodyHeight();
		state.boundingBoxWidth = 0.6F;
		state.scale = 1F;
		// (before 1.21.9 the GUI draws entities full bright by itself)
		//? if >=1.21.9 {
		/*state.lightCoords = FULL_BRIGHT;
		*///?}
		state.ageInTicks = time;
		state.bodyRot = 180F + 25F + turn; // turned a little, so it doesn't look flat (+ how far you dragged it)
		state.yRot = 0F;
		state.xRot = 0F;
		return state;
	}

	public Component title() {
		return Component.literal(zombie ? "Preview (zombie)" : "Preview");
	}
}
