package com.randomfruits.ability;

import java.util.List;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Shared aiming and target rules for all abilities. */
final class Targeting {
	private Targeting() {
	}

	/** Skips the caster, teammates, the caster's pets, armor stands, and players when PvP is off. */
	static boolean canHit(ServerPlayer caster, LivingEntity target) {
		if (target == caster || !target.isAlive() || target.isSpectator() || target instanceof ArmorStand) {
			return false;
		}

		if (target instanceof Player other && !caster.canHarmPlayer(other)) {
			return false;
		}

		if (target instanceof TamableAnimal pet && pet.getOwner() == caster) {
			return false;
		}

		return !caster.isAlliedTo(target);
	}

	/** First solid block along the look direction, or the point at full range. */
	static Vec3 aim(ServerPlayer player, double range) {
		Vec3 eye = player.getEyePosition();
		Vec3 end = eye.add(player.getLookAngle().scale(range));
		return player.level().clip(new ClipContext(eye, end,
				ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
	}

	/** Every valid target touched by the line, so rays pierce through groups. */
	static List<LivingEntity> inLine(ServerPlayer caster, Vec3 from, Vec3 to, double radius) {
		AABB area = new AABB(from, to).inflate(radius + 1.0);
		return caster.level().getEntitiesOfClass(LivingEntity.class, area, target -> {
			AABB box = target.getBoundingBox().inflate(radius);
			return canHit(caster, target) && (box.contains(from) || box.clip(from, to).isPresent());
		});
	}

	static List<LivingEntity> inSphere(ServerPlayer caster, ServerLevel level, Vec3 center, double radius) {
		AABB area = new AABB(center, center).inflate(radius);
		return level.getEntitiesOfClass(LivingEntity.class, area,
				target -> canHit(caster, target) && target.distanceToSqr(center) <= radius * radius);
	}

	static void drawLine(ServerLevel level, ParticleOptions particle, Vec3 from, Vec3 to, double step, double spread) {
		Vec3 path = to.subtract(from);
		int points = Math.max(1, (int) (path.length() / step));

		for (int i = 1; i <= points; i++) {
			Vec3 point = from.add(path.scale((double) i / points));
			level.sendParticles(particle, point.x, point.y, point.z, 1, spread, spread, spread, 0.0);
		}
	}

	static void push(LivingEntity target, Vec3 velocity) {
		target.setDeltaMovement(velocity);
		target.syncVelocity = true;
	}
}
