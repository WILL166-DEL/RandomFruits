package com.randomfruits.ability;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import com.randomfruits.fruit.FruitManager;
import com.randomfruits.fruit.FruitType;

/** The abilities themselves. Runs on the server only. */
public final class FruitAbilities {
	public static final int FLAME_FLIGHT_TICKS = 160;
	private static final int LIGHT_FLIGHT_TICKS = 60;

	private static final double BEAM_RANGE = 10.0;
	private static final double VORTEX_RANGE = 24.0;
	private static final double STEP_RANGE = 10.0;
	private static final double SPIRAL_RADIUS = 6.0;
	private static final double RAY_RANGE = 40.0;

	private FruitAbilities() {
	}

	/** Returns true if the ability happened and its cooldown should start. */
	public static boolean use(ServerPlayer player, FruitType type, int slot) {
		return switch (type) {
			case FLAME -> switch (slot) {
				case 0 -> fireBullet(player);
				case 1 -> flameFlight(player);
				default -> fireBeam(player);
			};
			case DARK -> switch (slot) {
				case 0 -> darkHole(player);
				case 1 -> shadowStep(player);
				default -> blackSpiral(player);
			};
			case LIGHT -> switch (slot) {
				case 0 -> lightRay(player);
				case 1 -> lightFlight(player);
				default -> false;
			};
		};
	}

	// ---- Flame ----

	private static boolean fireBullet(ServerPlayer player) {
		ServerLevel level = player.level();
		level.addFreshEntity(new FireBullet(level, player, player.getLookAngle()));
		sound(player, SoundEvents.BLAZE_SHOOT.value(), 1.2F);
		return true;
	}

	private static boolean flameFlight(ServerPlayer player) {
		// Lift off first: the client cancels flying while the player touches the ground.
		player.setDeltaMovement(player.getDeltaMovement().add(0.0, 0.7, 0.0));
		player.syncVelocity = true;
		FruitManager.startFlight(player, FLAME_FLIGHT_TICKS, true);
		sound(player, SoundEvents.FIRECHARGE_USE, 0.8F);
		return true;
	}

	private static boolean fireBeam(ServerPlayer player) {
		ServerLevel level = player.level();
		Vec3 from = player.getEyePosition();
		Vec3 to = Targeting.aim(player, BEAM_RANGE);
		Targeting.drawLine(level, ParticleTypes.FLAME, from.add(0.0, -0.3, 0.0), to, 0.2, 0.08);

		for (LivingEntity target : Targeting.inLine(player, from, to, 0.5)) {
			target.hurtServer(level, level.damageSources().playerAttack(player), 7.0F);
			target.igniteForSeconds(6.0F);
		}

		sound(player, SoundEvents.FIRECHARGE_USE, 1.4F);
		return true;
	}

	// ---- Dark ----

	private static boolean darkHole(ServerPlayer player) {
		DarkVortex.spawn(player, Targeting.aim(player, VORTEX_RANGE));
		sound(player, SoundEvents.WITHER_SHOOT, 0.5F);
		return true;
	}

	private static boolean shadowStep(ServerPlayer player) {
		ServerLevel level = player.level();
		Vec3 look = player.getLookAngle();
		double reach = Targeting.aim(player, STEP_RANGE).distanceTo(player.getEyePosition());

		// Walk back from the farthest point until the player's whole body fits.
		for (double distance = reach; distance >= 1.0; distance -= 0.5) {
			for (double lift = 0.0; lift <= 1.0; lift += 0.5) {
				Vec3 offset = look.scale(distance).add(0.0, lift, 0.0);
				AABB body = player.getBoundingBox().move(offset);

				if (level.noCollision(player, body) && level.getWorldBorder().isWithinBounds(body)) {
					Vec3 target = player.position().add(offset);
					smoke(level, player.position());
					player.teleportTo(target.x, target.y, target.z);
					player.resetFallDistance();
					smoke(level, target);
					sound(player, SoundEvents.ENDERMAN_TELEPORT, 0.6F);
					return true;
				}
			}
		}

		return false;
	}

	private static boolean blackSpiral(ServerPlayer player) {
		ServerLevel level = player.level();
		Vec3 center = player.position().add(0.0, 1.0, 0.0);

		for (int i = 0; i < 90; i++) {
			double angle = i * 0.35;
			double distance = SPIRAL_RADIUS * i / 90.0;
			level.sendParticles(i % 3 == 0 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.SQUID_INK,
					center.x + Math.cos(angle) * distance, center.y, center.z + Math.sin(angle) * distance,
					1, 0.05, 0.2, 0.05, 0.02);
		}

		for (LivingEntity target : Targeting.inSphere(player, level, center, SPIRAL_RADIUS)) {
			target.hurtServer(level, level.damageSources().playerAttack(player), 8.0F);
			target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0), player);

			// Blindness alone does not affect mob AI, so also make mobs lose their target.
			if (target instanceof Mob mob) {
				mob.setTarget(null);
			}

			Vec3 away = target.position().subtract(player.position());
			Vec3 flat = new Vec3(away.x, 0.0, away.z);
			Vec3 direction = flat.lengthSqr() < 1.0E-4 ? player.getLookAngle() : flat.normalize();
			Targeting.push(target, new Vec3(direction.x * 1.3, 0.5, direction.z * 1.3));
		}

		sound(player, SoundEvents.WARDEN_SONIC_BOOM, 0.7F);
		return true;
	}

	// ---- Light ----

	private static boolean lightRay(ServerPlayer player) {
		ServerLevel level = player.level();
		Vec3 from = player.getEyePosition();
		Vec3 to = Targeting.aim(player, RAY_RANGE);
		Targeting.drawLine(level, ParticleTypes.END_ROD, from.add(0.0, -0.2, 0.0), to, 0.4, 0.0);

		for (LivingEntity target : Targeting.inLine(player, from, to, 0.3)) {
			target.hurtServer(level, level.damageSources().playerAttack(player), 9.0F);
		}

		sound(player, SoundEvents.BEACON_POWER_SELECT, 1.8F);
		return true;
	}

	private static boolean lightFlight(ServerPlayer player) {
		FruitManager.startFlight(player, LIGHT_FLIGHT_TICKS, false);
		sound(player, SoundEvents.BEACON_ACTIVATE, 1.8F);
		return true;
	}

	// ---- Helpers ----

	private static void smoke(ServerLevel level, Vec3 pos) {
		level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.x, pos.y + 1.0, pos.z, 25, 0.3, 0.6, 0.3, 0.02);
	}

	private static void sound(ServerPlayer player, SoundEvent sound, float pitch) {
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
				sound, SoundSource.PLAYERS, 1.0F, pitch);
	}
}
