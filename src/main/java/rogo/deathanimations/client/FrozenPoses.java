package rogo.deathanimations.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** "Stop in place": remembers where (and how) an entity was when it died, and keeps drawing it there. */
public final class FrozenPoses {
	private record Pose(double x, double y, double z, float bodyRot, float yRot, float xRot,
						float ageInTicks, float walkPos) {
	}

	/** entity id -> its pose at the moment it died */
	private static final Map<Integer, Pose> poses = new HashMap<>();

	private FrozenPoses() {
	}

	/**
	 * @param freezeBody also freeze rotation and the small idle movements (for the Freeze style)
	 */
	public static void apply(LivingEntity entity, LivingEntityRenderState state, boolean freezeBody) {
		Pose pose = poses.computeIfAbsent(entity.getId(), id -> new Pose(state.x, state.y, state.z,
				state.bodyRot, state.yRot, state.xRot, state.ageInTicks, state.walkAnimationPos));
		state.x = pose.x();
		state.y = pose.y();
		state.z = pose.z();
		if (freezeBody) {
			state.bodyRot = pose.bodyRot();
			state.yRot = pose.yRot();
			state.xRot = pose.xRot();
			state.ageInTicks = pose.ageInTicks();
			state.walkAnimationPos = pose.walkPos();
		}
	}

	/** Where the frozen body is drawn, or null if it isn't frozen (or hasn't been drawn yet). */
	public static Vec3 positionOf(Entity entity) {
		Pose pose = poses.get(entity.getId());
		return pose == null ? null : new Vec3(pose.x(), pose.y(), pose.z());
	}

	/** Every tick: forget entities that are gone or alive again. */
	public static void tick() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) {
			poses.clear();
			return;
		}
		poses.keySet().removeIf(id -> {
			Entity entity = mc.level.getEntity(id);
			return !(entity instanceof LivingEntity living) || !DeathStyles.isDying(living);
		});
	}
}
