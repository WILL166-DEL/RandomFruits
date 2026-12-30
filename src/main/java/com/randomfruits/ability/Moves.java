package com.randomfruits.ability;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import com.randomfruits.deathmatch.Deathmatch;

/** Building blocks shared by the fruits. None of them break or place blocks. */
final class Moves {
	private static final int PROJECTILE_LIFETIME = 50;

	private Moves() {
	}

	/** A particle projectile. It hurts what it touches, or everything within splash when that is above 0. */
	static void shoot(ServerPlayer caster, Vec3 direction, ParticleOptions particle,
			double speed, double gravity, double splash, Strike strike) {
		ServerLevel level = caster.level();
		Vec3[] state = {caster.getEyePosition(), direction.normalize().scale(speed)};

		ActiveEffects.run(caster, age -> {
			Vec3 from = state[0];
			Vec3 to = from.add(state[1]);
			Vec3 stop = level.clip(new ClipContext(from, to,
					ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster)).getLocation();
			boolean hitBlock = stop.distanceTo(to) > 1.0E-3;
			Targeting.drawLine(level, particle, from, stop, 0.35, 0.06);
			LivingEntity target = closest(Targeting.inLine(caster, from, stop, 0.4), from);

			if (target != null || hitBlock) {
				Vec3 impact = target == null ? stop : target.getBoundingBox().getCenter();

				if (splash > 0.0) {
					burst(level, particle, impact, splash);

					for (LivingEntity hit : Targeting.inSphere(caster, level, impact, splash)) {
						strike.apply(caster, hit, impact);
					}
				} else if (target != null) {
					strike.apply(caster, target, from);
				}

				return false;
			}

			state[0] = to;
			state[1] = state[1].add(0.0, -gravity, 0.0);
			return age < PROJECTILE_LIFETIME;
		});
	}

	/** Several projectiles side by side; spread is the angle between them in degrees. */
	static void volley(ServerPlayer caster, int count, double spread, ParticleOptions particle,
			double speed, double gravity, double splash, Strike strike) {
		Vec3 look = caster.getLookAngle();

		for (int i = 0; i < count; i++) {
			double angle = Math.toRadians((i - (count - 1) / 2.0) * spread);
			Vec3 direction = new Vec3(
					look.x * Math.cos(angle) - look.z * Math.sin(angle), look.y,
					look.x * Math.sin(angle) + look.z * Math.cos(angle));
			shoot(caster, direction, particle, speed, gravity, splash, strike);
		}
	}

	/** An instant ray through everything up to the first wall. Returns how many targets it hit. */
	static int beam(ServerPlayer caster, double range, double radius, ParticleOptions particle, Strike strike) {
		Vec3 from = caster.getEyePosition();
		Vec3 to = Targeting.aim(caster, range);
		Targeting.drawLine(caster.level(), particle, from.add(0.0, -0.25, 0.0), to, 0.3, radius * 0.15);
		List<LivingEntity> targets = Targeting.inLine(caster, from, to, radius);

		for (LivingEntity target : targets) {
			strike.apply(caster, target, from);
		}

		return targets.size();
	}

	/** Hits everything around a point at once. */
	static int nova(ServerPlayer caster, Vec3 center, double radius, ParticleOptions particle, Strike strike) {
		ServerLevel level = caster.level();
		Vec3 middle = center.add(0.0, 1.0, 0.0);

		for (int ring = 1; ring <= 3; ring++) {
			double distance = radius * ring / 3.0;
			int points = (int) (distance * 6.0) + 6;

			for (int i = 0; i < points; i++) {
				double angle = Math.PI * 2.0 * i / points;
				level.sendParticles(particle, middle.x + Math.cos(angle) * distance, middle.y,
						middle.z + Math.sin(angle) * distance, 1, 0.1, 0.25, 0.1, 0.02);
			}
		}

		List<LivingEntity> targets = Targeting.inSphere(caster, level, middle, radius);

		for (LivingEntity target : targets) {
			strike.apply(caster, target, center);
		}

		return targets.size();
	}

	/** An area that stays for a while and strikes twice a second. Pull above 0 drags targets inward. */
	static void zone(ServerPlayer caster, Vec3 center, double radius, int seconds, double pull,
			ParticleOptions particle, Strike strike) {
		ServerLevel level = caster.level();

		ActiveEffects.run(caster, age -> {
			for (int arm = 0; arm < 4; arm++) {
				double angle = age * 0.35 + arm * Math.PI / 2.0;
				double distance = radius * ((age * 3 + arm * 5) % 20 + 1) / 20.0;
				level.sendParticles(particle, center.x + Math.cos(angle) * distance, center.y + 0.4,
						center.z + Math.sin(angle) * distance, 2, 0.15, 0.3, 0.15, 0.01);
			}

			for (LivingEntity target : Targeting.inSphere(caster, level, center, radius)) {
				if (pull > 0.0) {
					Vec3 inward = center.subtract(target.position());
					double distance = inward.length();

					if (distance > 0.6) {
						Targeting.push(target, target.getDeltaMovement().scale(0.4).add(inward.scale(pull / distance)));
					}
				}

				if (age % 10 == 9) {
					strike.apply(caster, target, center);
				}
			}

			return age + 1 < seconds * 20;
		});
	}

	/** Launches the caster, hurting each target they pass once. */
	static void dash(ServerPlayer caster, Vec3 velocity, ParticleOptions particle, Strike strike) {
		ServerLevel level = caster.level();
		Set<Integer> alreadyHit = new HashSet<>();
		Targeting.push(caster, velocity);
		caster.resetFallDistance();

		ActiveEffects.run(caster, age -> {
			Vec3 body = caster.position().add(0.0, 0.9, 0.0);
			level.sendParticles(particle, body.x, body.y, body.z, 6, 0.3, 0.5, 0.3, 0.02);

			for (LivingEntity target : Targeting.inSphere(caster, level, body, 2.2)) {
				if (alreadyHit.add(target.getId())) {
					strike.apply(caster, target, body);
				}
			}

			return age < 12;
		});
	}

	/** Teleports along the look direction to the farthest spot where the body fits. */
	static boolean blink(ServerPlayer caster, double range, ParticleOptions particle) {
		Vec3 look = caster.getLookAngle();
		double reach = Targeting.aim(caster, range).distanceTo(caster.getEyePosition());

		for (double distance = reach; distance >= 1.0; distance -= 0.5) {
			for (double lift = 0.0; lift <= 1.0; lift += 0.5) {
				if (moveTo(caster, caster.position().add(look.scale(distance)).add(0.0, lift, 0.0), particle)) {
					return true;
				}
			}
		}

		return false;
	}

	/** Teleports if the caster fits there and it is inside the world border. */
	static boolean moveTo(ServerPlayer caster, Vec3 spot, ParticleOptions particle) {
		ServerLevel level = caster.level();
		AABB body = caster.getBoundingBox().move(spot.subtract(caster.position()));

		if (!level.noCollision(caster, body) || !level.getWorldBorder().isWithinBounds(body)) {
			return false;
		}

		burst(level, particle, caster.position().add(0.0, 1.0, 0.0), 0.6);
		caster.teleportTo(spot.x, spot.y, spot.z);
		caster.resetFallDistance();
		burst(level, particle, spot.add(0.0, 1.0, 0.0), 0.6);
		return true;
	}

	static void buff(ServerPlayer player, Holder<MobEffect> effect, int seconds, int amplifier) {
		player.addEffect(new MobEffectInstance(effect, seconds * 20, amplifier));
	}

	/** Heals the caster and teammates. Outside a deathmatch every nearby player counts as a teammate. */
	static void healAround(ServerPlayer caster, double radius, float amount, ParticleOptions particle) {
		AABB area = caster.getBoundingBox().inflate(radius);

		for (Player player : caster.level().getEntitiesOfClass(Player.class, area, Player::isAlive)) {
			if (player == caster || caster.isAlliedTo(player) || !Deathmatch.isActive()) {
				player.heal(amount);
				burst(caster.level(), particle, player.position().add(0.0, 1.2, 0.0), 0.5);
			}
		}
	}

	/** Lightning for show only: it starts no fires and does no damage of its own. */
	static void lightning(ServerLevel level, Vec3 pos) {
		LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);

		if (bolt != null) {
			bolt.setVisualOnly(true);
			bolt.setPos(pos.x, pos.y, pos.z);
			level.addFreshEntity(bolt);
		}
	}

	static void burst(ServerLevel level, ParticleOptions particle, Vec3 pos, double size) {
		level.sendParticles(particle, pos.x, pos.y, pos.z, 12 + (int) (size * 8.0),
				size * 0.5, size * 0.5, size * 0.5, 0.05);
	}

	static LivingEntity closest(List<LivingEntity> targets, Vec3 point) {
		LivingEntity best = null;

		for (LivingEntity target : targets) {
			if (best == null || target.distanceToSqr(point) < best.distanceToSqr(point)) {
				best = target;
			}
		}

		return best;
	}

	static void sound(Entity at, SoundEvent sound, double pitch) {
		at.level().playSound(null, at.getX(), at.getY(), at.getZ(), sound, SoundSource.PLAYERS, 1.0F, (float) pitch);
	}
}
