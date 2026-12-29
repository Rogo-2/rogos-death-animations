package rogo.deathanimations.client;

import com.mojang.math.Transformation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
//? if <26.1 {
/*import net.minecraft.world.entity.EntityType;
*///?}
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The preview stage: a flat floor high above the build limit, so previews never have walls, caves or
 * builds in the way. The floor is made of display entities (like server holograms) that exist only on
 * your screen: the server knows nothing about it and can't change it.
 */
public final class PreviewStage {
	/**
	 * The floor gets coarser step by step, so you never see one sharp edge where the grass changes size:
	 * {tile size, how far out (blocks from the middle)}. Each ring's edge is a multiple of the next tile size.
	 */
	private static final int[][] HIGH = {
			{1, 20},
			{2, 32},
			{4, 56},
			{8, 96},
			{16, 160},
	};

	/** Low quality: far fewer tiles (about 900 instead of 3,400) for slower computers. */
	private static final int[][] LOW = {
			{1, 8},
			{4, 32},
			{16, 160},
	};

	private static final List<Display.BlockDisplay> parts = new ArrayList<>();
	private static Vec3 origin;
	private static int nextId = -3_000_000;

	private PreviewStage() {
	}

	public static boolean active() {
		return origin != null;
	}

	/** Where the body stands: the middle of the stage, on the floor. */
	public static Vec3 origin() {
		return origin;
	}

	/** Builds the stage above you and returns where the body should stand. */
	public static Vec3 build(ClientLevel level, LocalPlayer player) {
		remove();
		// above the build limit, so no real block can be in the shot (higher if a server raised the limit)
		double y = Math.max(360, level.getMaxY() + 40);
		origin = new Vec3(Math.floor(player.getX()) + 0.5, y, Math.floor(player.getZ()) + 0.5);
		BlockState floor = Blocks.GRASS_BLOCK.defaultBlockState();

		int inner = 0;
		for (int[] ring : ModConfig.get().previewStageHighQuality ? HIGH : LOW) {
			int size = ring[0], outer = ring[1];
			for (int x = -outer; x < outer; x += size) {
				for (int z = -outer; z < outer; z += size) {
					if (x >= -inner && x < inner && z >= -inner && z < inner) continue; // the finer ring has it
					add(level, floor, x, -1F, z, size, 1F);
				}
			}
			inner = outer;
		}
		// everything else, out to past your render distance: one big floor a hair lower, so it never flickers
		int radius = Math.max(96, Minecraft.getInstance().options.getEffectiveRenderDistance() * 16 + 64);
		add(level, floor, -radius, -1.05F, -radius, radius * 2, 1F);
		return origin;
	}

	private static void add(ClientLevel level, BlockState block, float x, float y, float z, float size, float height) {
		//? if >=26.2 {
		Display.BlockDisplay part = new Display.BlockDisplay(net.minecraft.world.entity.EntityTypes.BLOCK_DISPLAY, level);
		//?} else {
		/*Display.BlockDisplay part = new Display.BlockDisplay(net.minecraft.world.entity.EntityType.BLOCK_DISPLAY, level);
		*///?}
		part.setId(nextId--);
		part.setPos(origin.x, origin.y, origin.z); // every part sits in the middle; the offset moves the block
		part.setBlockState(block);
		part.setTransformation(new Transformation(new Vector3f(x, y, z), new Quaternionf(),
				new Vector3f(size, height, size), new Quaternionf()));
		part.setViewRange(8F);
		part.setWidth(0F); // width 0 = never culled (it's bigger than its box)
		level.addEntity(part);
		part.tick(); // builds what it draws now, not a tick later (no flicker)
		parts.add(part);
	}

	/** Height of the floor, or NaN when there's no stage. */
	public static double floorY() {
		return origin == null ? Double.NaN : origin.y;
	}

	public static void remove() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level != null) {
			for (Display.BlockDisplay part : parts) {
				if (part.level() == mc.level) mc.level.removeEntity(part.getId(), Entity.RemovalReason.DISCARDED);
			}
		}
		parts.clear();
		origin = null;
	}
}
