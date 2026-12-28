package com.randomfruits.ability;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** The Dark Hole: pulls targets toward a point for three seconds and hurts them on the way. */
public final class DarkVortex {
	private static final int LIFETIME = 60;
	private static final int DAMAGE_INTERVAL = 10;
	private static final double RADIUS = 7.0;
	private static final double PULL_SPEED = 0.45;
	private static final float DAMAGE = 3.0F;

	private static final List<DarkVortex> ACTIVE = new ArrayList<>();

	private final ServerLevel level;
	private final ServerPlayer caster;
	private final Vec3 center;
	private int age;

	private DarkVortex(ServerLevel level, ServerPlayer caster, Vec3 center) {
		this.level = level;
		this.caster = caster;
		this.center = center;
	}

	static void spawn(ServerPlayer caster, Vec3 center) {
		ACTIVE.add(new DarkVortex(caster.level(), caster, center));
	}

	public static void tickAll() {
		ACTIVE.removeIf(vortex -> !vortex.tick());
	}

	public static void clearAll() {
		ACTIVE.clear();
	}

	/** Returns false once the vortex is finished. */
	private boolean tick() {
		// Also ends when the caster logs out, dies or changes dimension.
		if (age++ >= LIFETIME || caster.isRemoved() || caster.level() != level) {
			return false;
		}

		drawSpiral();

		for (LivingEntity target : Targeting.inSphere(caster, level, center, RADIUS)) {
			Vec3 toCenter = center.subtract(target.position());
			double distance = toCenter.length();

			if (distance > 0.6) {
				Vec3 pull = toCenter.scale(PULL_SPEED / distance);
				Targeting.push(target, target.getDeltaMovement().scale(0.4).add(pull));
			}

			if (age % DAMAGE_INTERVAL == 0) {
				target.hurtServer(level, level.damageSources().playerAttack(caster), DAMAGE);
			}
		}

		return true;
	}

	private void drawSpiral() {
		for (int arm = 0; arm < 3; arm++) {
			double angle = age * 0.45 + arm * (Math.PI * 2.0 / 3.0);
			double distance = 0.6 + (LIFETIME - age) % 20 * 0.15;
			level.sendParticles(ParticleTypes.SQUID_INK,
					center.x + Math.cos(angle) * distance, center.y + 0.4, center.z + Math.sin(angle) * distance,
					1, 0.0, 0.1, 0.0, 0.0);
			level.sendParticles(ParticleTypes.REVERSE_PORTAL,
					center.x + Math.cos(angle) * distance * 1.8, center.y + 0.5, center.z + Math.sin(angle) * distance * 1.8,
					3, 0.1, 0.2, 0.1, 0.02);
		}
	}
}
