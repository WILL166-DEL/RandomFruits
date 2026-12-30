package com.randomfruits.ability;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;

import com.randomfruits.fruit.FruitManager;

/**
 * Every ability, grouped by fruit. Each method runs on the server and returns true
 * when the ability happened and its cooldown should start.
 */
public final class FruitAbilities {
	/** The longest flight of any fruit; also used to reject broken saved times. */
	public static final int LONG_FLIGHT_TICKS = 160;
	private static final int SHORT_FLIGHT_TICKS = 60;

	private static final int REWIND_SECONDS = 5;
	private static final double REWIND_MAX_DISTANCE = 100.0;

	private record Moment(ServerLevel level, Vec3 pos, float health) {
	}

	private static final Map<UUID, Deque<Moment>> HISTORY = new HashMap<>();

	private FruitAbilities() {
	}

	private static boolean hover(ServerPlayer p) {
		// Lift off first: the client cancels flying while the player touches the ground.
		Targeting.push(p, p.getDeltaMovement().add(0.0, 0.7, 0.0));
		FruitManager.startFlight(p, LONG_FLIGHT_TICKS, true);
		return true;
	}

	private static Vec3 forward(ServerPlayer p, double speed, double up) {
		return p.getLookAngle().scale(speed).add(0.0, up, 0.0);
	}

	// ---- Flame ----

	public static boolean fireBullet(ServerPlayer p) {
		p.level().addFreshEntity(new FireBullet(p.level(), p, p.getLookAngle()));
		Moves.sound(p, SoundEvents.BLAZE_SHOOT.value(), 1.2);
		return true;
	}

	public static boolean flameFlight(ServerPlayer p) {
		Moves.sound(p, SoundEvents.FIRECHARGE_USE, 0.8);
		return hover(p);
	}

	public static boolean fireBeam(ServerPlayer p) {
		Moves.beam(p, 10.0, 0.5, ParticleTypes.FLAME, Strike.of(7).fire(6));
		Moves.sound(p, SoundEvents.FIRECHARGE_USE, 1.4);
		return true;
	}

	// ---- Dark ----

	public static boolean darkHole(ServerPlayer p) {
		Moves.zone(p, Targeting.aim(p, 24.0), 7.0, 3, 0.45, ParticleTypes.SQUID_INK, Strike.of(3));
		Moves.sound(p, SoundEvents.WITHER_SHOOT, 0.5);
		return true;
	}

	public static boolean shadowStep(ServerPlayer p) {
		if (!Moves.blink(p, 10.0, ParticleTypes.LARGE_SMOKE)) {
			return false;
		}

		Moves.sound(p, SoundEvents.ENDERMAN_TELEPORT, 0.6);
		return true;
	}

	public static boolean blackSpiral(ServerPlayer p) {
		blindMobs(p, 6.0);
		Moves.nova(p, p.position(), 6.0, ParticleTypes.SQUID_INK,
				Strike.of(8).push(1.3, 0.5).status(MobEffects.BLINDNESS, 5, 0));
		Moves.sound(p, SoundEvents.WARDEN_SONIC_BOOM, 0.7);
		return true;
	}

	/** Blindness alone does not affect mob AI, so blinded mobs also lose their target. */
	private static void blindMobs(ServerPlayer p, double radius) {
		for (LivingEntity target : Targeting.inSphere(p, p.level(), p.position().add(0.0, 1.0, 0.0), radius)) {
			if (target instanceof Mob mob) {
				mob.setTarget(null);
			}
		}
	}

	// ---- Light ----

	public static boolean lightRay(ServerPlayer p) {
		Moves.beam(p, 40.0, 0.3, ParticleTypes.END_ROD, Strike.of(9));
		Moves.sound(p, SoundEvents.BEACON_POWER_SELECT, 1.8);
		return true;
	}

	public static boolean lightFlight(ServerPlayer p) {
		FruitManager.startFlight(p, SHORT_FLIGHT_TICKS, false);
		Moves.sound(p, SoundEvents.BEACON_ACTIVATE, 1.8);
		return true;
	}

	// ---- Frost: slows, then shatters ----

	public static boolean icicleFan(ServerPlayer p) {
		Moves.volley(p, 5, 7.0, ParticleTypes.SNOWFLAKE, 1.6, 0.02, 0.0,
				Strike.of(4).status(MobEffects.SLOWNESS, 4, 1));
		Moves.sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 1.6);
		return true;
	}

	public static boolean blackIceSlide(ServerPlayer p) {
		Moves.dash(p, forward(p, 1.7, 0.15), ParticleTypes.SNOWFLAKE, Strike.of(3).status(MobEffects.SLOWNESS, 3, 3));
		Moves.sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 0.7);
		return true;
	}

	public static boolean deepWinter(ServerPlayer p) {
		Moves.nova(p, p.position(), 8.0, ParticleTypes.SNOWFLAKE, Strike.of(6)
				.status(MobEffects.SLOWNESS, 4, 6).status(MobEffects.WEAKNESS, 6, 0));
		Moves.sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 0.5);
		return true;
	}

	// ---- Storm: bolts that jump between targets ----

	public static boolean forkedBolt(ServerPlayer p) {
		Vec3 aim = Targeting.aim(p, 30.0);
		List<LivingEntity> near = Targeting.inSphere(p, p.level(), aim, 6.0);
		Moves.lightning(p.level(), aim);

		for (LivingEntity target : near.subList(0, Math.min(4, near.size()))) {
			Targeting.drawLine(p.level(), ParticleTypes.ELECTRIC_SPARK, aim, target.position().add(0.0, 1.0, 0.0), 0.2, 0.1);
			Strike.of(9).apply(p, target, aim);
		}

		return true;
	}

	public static boolean sparkJump(ServerPlayer p) {
		if (!Moves.blink(p, 14.0, ParticleTypes.ELECTRIC_SPARK)) {
			return false;
		}

		Moves.nova(p, p.position(), 3.0, ParticleTypes.ELECTRIC_SPARK, Strike.of(5));
		Moves.sound(p, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.6);
		return true;
	}

	public static boolean thunderhead(ServerPlayer p) {
		Vec3 center = Targeting.aim(p, 20.0);
		Moves.zone(p, center, 6.0, 4, 0.0, ParticleTypes.ELECTRIC_SPARK, Strike.of(3).status(MobEffects.GLOWING, 3, 0));
		Moves.lightning(p.level(), center);
		return true;
	}

	// ---- Tide: pushes and drags ----

	public static boolean waterLance(ServerPlayer p) {
		Moves.shoot(p, p.getLookAngle(), ParticleTypes.SPLASH, 1.8, 0.02, 2.0, Strike.of(6).push(0.9, 0.3));
		Moves.sound(p, SoundEvents.GENERIC_SPLASH, 1.3);
		return true;
	}

	public static boolean crestRide(ServerPlayer p) {
		Moves.dash(p, forward(p, 1.8, 0.35), ParticleTypes.SPLASH, Strike.of(3).push(1.0, 0.4));
		Moves.buff(p, MobEffects.DOLPHINS_GRACE, 8, 0);
		Moves.sound(p, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.0);
		return true;
	}

	public static boolean undertow(ServerPlayer p) {
		Moves.nova(p, p.position(), 9.0, ParticleTypes.BUBBLE_POP, Strike.of(5).push(-1.1, 0.25));
		Moves.sound(p, SoundEvents.GENERIC_SPLASH, 0.5);
		return true;
	}

	// ---- Stone: slow and heavy ----

	public static boolean boulderToss(ServerPlayer p) {
		Moves.shoot(p, p.getLookAngle().add(0.0, 0.15, 0.0), ParticleTypes.POOF, 1.2, 0.05, 2.5,
				Strike.of(8).push(0.6, 0.35));
		Moves.sound(p, SoundEvents.ANVIL_LAND, 0.5);
		return true;
	}

	public static boolean bedrockSkin(ServerPlayer p) {
		Moves.buff(p, MobEffects.RESISTANCE, 6, 2);
		Moves.buff(p, MobEffects.SLOWNESS, 6, 0);
		Moves.sound(p, SoundEvents.ANVIL_LAND, 0.8);
		return true;
	}

	public static boolean groundBreaker(ServerPlayer p) {
		Moves.nova(p, p.position(), 7.0, ParticleTypes.POOF, Strike.of(7).push(0.2, 0.95));
		Moves.sound(p, SoundEvents.MACE_SMASH_GROUND_HEAVY, 0.8);
		return true;
	}

	// ---- Gale: movement ----

	public static boolean airBlade(ServerPlayer p) {
		Moves.beam(p, 18.0, 0.8, ParticleTypes.SWEEP_ATTACK, Strike.of(6).push(0.7, 0.2));
		Moves.sound(p, SoundEvents.BREEZE_SHOOT, 1.4);
		return true;
	}

	public static boolean updraft(ServerPlayer p) {
		Moves.dash(p, forward(p, 0.6, 1.5), ParticleTypes.CLOUD, Strike.of(0).push(0.8, 0.4));
		Moves.buff(p, MobEffects.SLOW_FALLING, 5, 0);
		Moves.sound(p, SoundEvents.BREEZE_JUMP, 1.0);
		return true;
	}

	public static boolean whirlwind(ServerPlayer p) {
		Moves.zone(p, Targeting.aim(p, 18.0), 5.0, 4, 0.25, ParticleTypes.CLOUD,
				Strike.of(2).status(MobEffects.LEVITATION, 1, 1));
		Moves.sound(p, SoundEvents.BREEZE_SHOOT, 0.6);
		return true;
	}

	// ---- Bloom: the healer ----

	public static boolean thornFan(ServerPlayer p) {
		Moves.volley(p, 3, 10.0, ParticleTypes.CHERRY_LEAVES, 1.4, 0.0, 0.0,
				Strike.of(4).status(MobEffects.POISON, 4, 0));
		Moves.sound(p, SoundEvents.BREEZE_SHOOT, 1.8);
		return true;
	}

	public static boolean petalMend(ServerPlayer p) {
		Moves.healAround(p, 6.0, 8.0F, ParticleTypes.HEART);
		Moves.sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2);
		return true;
	}

	public static boolean rootSnare(ServerPlayer p) {
		Moves.zone(p, Targeting.aim(p, 16.0), 4.0, 4, 0.0, ParticleTypes.HAPPY_VILLAGER,
				Strike.of(2).status(MobEffects.SLOWNESS, 1, 6));
		Moves.sound(p, SoundEvents.SPIDER_AMBIENT, 0.6);
		return true;
	}

	// ---- Spore: damage over time ----

	public static boolean sporePod(ServerPlayer p) {
		Moves.shoot(p, p.getLookAngle(), ParticleTypes.WARPED_SPORE, 1.1, 0.02, 3.0,
				Strike.of(3).status(MobEffects.POISON, 6, 1));
		Moves.sound(p, SoundEvents.SLIME_ATTACK, 0.6);
		return true;
	}

	public static boolean mushroomHop(ServerPlayer p) {
		Vec3 start = p.position();
		Moves.zone(p, start, 3.0, 4, 0.0, ParticleTypes.CRIMSON_SPORE, Strike.of(1).status(MobEffects.NAUSEA, 5, 0));
		Moves.dash(p, forward(p, 0.9, 0.9), ParticleTypes.CRIMSON_SPORE, Strike.of(0));
		Moves.sound(p, SoundEvents.SLIME_JUMP, 0.8);
		return true;
	}

	public static boolean rotGarden(ServerPlayer p) {
		Moves.zone(p, p.position(), 6.0, 6, 0.0, ParticleTypes.MYCELIUM,
				Strike.of(1).status(MobEffects.WITHER, 2, 1).status(MobEffects.HUNGER, 4, 1));
		Moves.sound(p, SoundEvents.SPIDER_AMBIENT, 0.4);
		return true;
	}

	// ---- Caldera: lobbed heat ----

	public static boolean slagLob(ServerPlayer p) {
		Moves.volley(p, 2, 12.0, ParticleTypes.LAVA, 1.0, 0.05, 2.5, Strike.of(6).fire(5));
		Moves.sound(p, SoundEvents.LAVA_POP, 0.7);
		return true;
	}

	public static boolean ventLeap(ServerPlayer p) {
		Moves.nova(p, p.position(), 4.0, ParticleTypes.LAVA, Strike.of(5).fire(4).push(0.7, 0.5));
		Moves.dash(p, forward(p, 0.8, 1.1), ParticleTypes.FLAME, Strike.of(0));
		Moves.sound(p, SoundEvents.FIRECHARGE_USE, 0.5);
		return true;
	}

	public static boolean ashfall(ServerPlayer p) {
		Moves.zone(p, Targeting.aim(p, 20.0), 6.0, 5, 0.0, ParticleTypes.CAMPFIRE_COSY_SMOKE,
				Strike.of(2).fire(2).status(MobEffects.BLINDNESS, 2, 0));
		Moves.sound(p, SoundEvents.LAVA_EXTINGUISH, 0.6);
		return true;
	}

	// ---- Orbit: weight ----

	public static boolean pressDown(ServerPlayer p) {
		Moves.nova(p, Targeting.aim(p, 24.0), 4.5, ParticleTypes.REVERSE_PORTAL,
				Strike.of(11).push(0.0, -1.2).status(MobEffects.SLOWNESS, 3, 4));
		Moves.sound(p, SoundEvents.MACE_SMASH_GROUND_HEAVY, 0.5);
		return true;
	}

	public static boolean weightless(ServerPlayer p) {
		Moves.sound(p, SoundEvents.BEACON_ACTIVATE, 0.6);
		return hover(p);
	}

	public static boolean moonfall(ServerPlayer p) {
		Vec3 center = Targeting.aim(p, 26.0);
		Moves.zone(p, center, 9.0, 3, 0.55, ParticleTypes.PORTAL, Strike.of(2));
		ActiveEffects.run(p, age -> {
			if (age < 60) {
				return true;
			}

			Moves.nova(p, center, 7.0, ParticleTypes.EXPLOSION, Strike.of(14).push(1.6, 0.8));
			Moves.sound(p, SoundEvents.GENERIC_EXPLODE.value(), 0.5);
			return false;
		});
		return true;
	}

	// ---- Echo: sound, repeated ----

	public static boolean doubleNote(ServerPlayer p) {
		Vec3 look = p.getLookAngle();
		Strike strike = Strike.of(5).push(0.5, 0.15);
		Moves.shoot(p, look, ParticleTypes.NOTE, 1.5, 0.0, 1.5, strike);
		ActiveEffects.run(p, age -> {
			if (age < 12) {
				return true;
			}

			Moves.shoot(p, look, ParticleTypes.NOTE, 1.5, 0.0, 1.5, strike);
			Moves.sound(p, SoundEvents.NOTE_BLOCK_BELL.value(), 1.6);
			return false;
		});
		Moves.sound(p, SoundEvents.NOTE_BLOCK_BELL.value(), 0.8);
		return true;
	}

	public static boolean tempo(ServerPlayer p) {
		Moves.buff(p, MobEffects.SPEED, 8, 2);
		Moves.buff(p, MobEffects.HASTE, 8, 2);
		Moves.sound(p, SoundEvents.NOTE_BLOCK_BASS.value(), 1.2);
		return true;
	}

	public static boolean encore(ServerPlayer p) {
		ActiveEffects.run(p, age -> {
			if (age % 10 == 0) {
				Moves.nova(p, p.position(), 3.0 + age / 10.0 * 2.0, ParticleTypes.NOTE, Strike.of(4).push(0.6, 0.2));
				Moves.sound(p, SoundEvents.NOTE_BLOCK_BASS.value(), 0.6 + age / 40.0);
			}

			return age < 30;
		});
		return true;
	}

	// ---- Clockwork: time ----

	public static boolean lostSecond(ServerPlayer p) {
		Moves.beam(p, 24.0, 0.6, ParticleTypes.WAX_ON, Strike.of(6)
				.status(MobEffects.SLOWNESS, 3, 9).status(MobEffects.MINING_FATIGUE, 3, 3));
		Moves.sound(p, SoundEvents.LODESTONE_COMPASS_LOCK, 0.8);
		return true;
	}

	/** Back to where the player stood five seconds ago, with the health they had then if it was higher. */
	public static boolean rewind(ServerPlayer p) {
		Deque<Moment> history = HISTORY.get(p.getUUID());

		if (history == null) {
			return false;
		}

		for (Moment moment : history) {
			if (moment.level() == p.level() && moment.pos().distanceTo(p.position()) <= REWIND_MAX_DISTANCE
					&& Moves.moveTo(p, moment.pos(), ParticleTypes.WAX_ON)) {
				p.setHealth(Math.max(p.getHealth(), Math.min(moment.health(), p.getMaxHealth())));
				history.clear();
				Moves.sound(p, SoundEvents.ILLUSIONER_MIRROR_MOVE, 1.4);
				return true;
			}
		}

		return false;
	}

	public static boolean stoppedClock(ServerPlayer p) {
		blindMobs(p, 10.0);
		Moves.nova(p, p.position(), 10.0, ParticleTypes.WAX_OFF, Strike.of(4)
				.status(MobEffects.SLOWNESS, 4, 9).status(MobEffects.WEAKNESS, 4, 3));
		Moves.sound(p, SoundEvents.BELL_BLOCK, 0.5);
		return true;
	}

	/** Called twice a second for Clockwork players. The oldest entry comes first. */
	public static void remember(ServerPlayer p) {
		Deque<Moment> history = HISTORY.computeIfAbsent(p.getUUID(), id -> new ArrayDeque<>());
		history.addLast(new Moment(p.level(), p.position(), p.getHealth()));

		while (history.size() > REWIND_SECONDS * 2) {
			history.removeFirst();
		}
	}

	public static void forget(ServerPlayer p) {
		HISTORY.remove(p.getUUID());
	}

	// ---- Mirror: trickery ----

	public static boolean shardSpray(ServerPlayer p) {
		Moves.volley(p, 7, 5.0, ParticleTypes.ENCHANTED_HIT, 1.9, 0.0, 0.0, Strike.of(3));
		Moves.sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 2.0);
		return true;
	}

	/** Trades places with whoever the player is looking at. */
	public static boolean tradePlaces(ServerPlayer p) {
		Vec3 eye = p.getEyePosition();
		LivingEntity target = Moves.closest(Targeting.inLine(p, eye, Targeting.aim(p, 24.0), 0.6), eye);

		if (target == null) {
			return false;
		}

		Vec3 mine = p.position();
		Vec3 theirs = target.position();
		target.teleportTo(mine.x, mine.y, mine.z);
		p.teleportTo(theirs.x, theirs.y, theirs.z);
		p.resetFallDistance();
		Moves.burst(p.level(), ParticleTypes.ENCHANTED_HIT, mine.add(0.0, 1.0, 0.0), 1.0);
		Moves.burst(p.level(), ParticleTypes.ENCHANTED_HIT, theirs.add(0.0, 1.0, 0.0), 1.0);
		Moves.sound(p, SoundEvents.ILLUSIONER_MIRROR_MOVE, 1.0);
		return true;
	}

	public static boolean silverShell(ServerPlayer p) {
		Moves.buff(p, MobEffects.ABSORPTION, 10, 2);
		Moves.buff(p, MobEffects.INVISIBILITY, 4, 0);
		Moves.sound(p, SoundEvents.ILLUSIONER_MIRROR_MOVE, 0.6);
		return true;
	}

	// ---- Gilded: gold ----

	public static boolean coinToss(ServerPlayer p) {
		Moves.volley(p, 3, 4.0, ParticleTypes.WAX_ON, 1.8, 0.01, 0.0, Strike.of(4));
		Moves.sound(p, SoundEvents.EXPERIENCE_ORB_PICKUP, 1.4);
		return true;
	}

	public static boolean goldenGuard(ServerPlayer p) {
		Moves.buff(p, MobEffects.ABSORPTION, 12, 1);
		Moves.sound(p, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.6);
		return true;
	}

	public static boolean payday(ServerPlayer p) {
		int hits = Moves.nova(p, p.position(), 6.0, ParticleTypes.WAX_ON, Strike.of(5).push(0.8, 0.3));
		// The more enemies it hits, the more it pays.
		p.heal(Math.min(10.0F, hits * 2.0F));
		Moves.buff(p, MobEffects.HASTE, 8, Math.min(2, hits));
		Moves.sound(p, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.9);
		return true;
	}

	// ---- Howl: close combat ----

	public static boolean pounce(ServerPlayer p) {
		Moves.dash(p, forward(p, 1.4, 0.45), ParticleTypes.CRIT, Strike.of(8).push(0.4, 0.2));
		Moves.sound(p, SoundEvents.RAVAGER_ROAR, 1.6);
		return true;
	}

	public static boolean warHowl(ServerPlayer p) {
		Moves.buff(p, MobEffects.STRENGTH, 8, 1);
		Moves.buff(p, MobEffects.SPEED, 8, 1);
		Moves.nova(p, p.position(), 8.0, ParticleTypes.CRIT, Strike.of(0).status(MobEffects.WEAKNESS, 6, 0));
		Moves.sound(p, SoundEvents.RAVAGER_ROAR, 1.0);
		return true;
	}

	public static boolean tripleRend(ServerPlayer p) {
		ActiveEffects.run(p, age -> {
			// Spaced so each slash lands after the target can be hurt again.
			if (age % 11 == 0) {
				Moves.beam(p, 5.0, 1.4, ParticleTypes.SWEEP_ATTACK, Strike.of(6));
				Moves.sound(p, SoundEvents.PHANTOM_SWOOP, 1.0 + age / 40.0);
			}

			return age < 22;
		});
		return true;
	}

	// ---- Comet: from above ----

	public static boolean starShower(ServerPlayer p) {
		Vec3 center = Targeting.aim(p, 32.0);
		ActiveEffects.run(p, age -> {
			if (age % 6 == 0) {
				Vec3 spot = center.add((p.getRandom().nextDouble() - 0.5) * 8.0, 0.0, (p.getRandom().nextDouble() - 0.5) * 8.0);
				Targeting.drawLine(p.level(), ParticleTypes.FIREWORK, spot.add(3.0, 14.0, 3.0), spot, 0.5, 0.05);
				Moves.nova(p, spot, 3.0, ParticleTypes.FLAME, Strike.of(7).fire(2));
				Moves.sound(p, SoundEvents.FIREWORK_ROCKET_LAUNCH, 0.7);
			}

			return age < 42;
		});
		return true;
	}

	public static boolean cometRide(ServerPlayer p) {
		FruitManager.startFlight(p, SHORT_FLIGHT_TICKS, false);
		Moves.sound(p, SoundEvents.FIREWORK_ROCKET_LAUNCH, 0.6);
		return true;
	}

	public static boolean lastLight(ServerPlayer p) {
		Moves.zone(p, p.position(), 8.0, 1, 0.6, ParticleTypes.FIREWORK, Strike.of(1));
		ActiveEffects.run(p, age -> {
			if (age < 25) {
				return true;
			}

			Moves.nova(p, p.position(), 8.0, ParticleTypes.EXPLOSION, Strike.of(13).fire(4).push(1.8, 0.7));
			Moves.sound(p, SoundEvents.GENERIC_EXPLODE.value(), 1.2);
			return false;
		});
		return true;
	}

	// ---- Wraith: life stealing ----

	public static boolean soulSip(ServerPlayer p) {
		int hits = Moves.beam(p, 16.0, 0.6, ParticleTypes.SOUL, Strike.of(7));
		p.heal(Math.min(8.0F, hits * 4.0F));
		Moves.sound(p, SoundEvents.SOUL_ESCAPE.value(), 0.8);
		return true;
	}

	public static boolean fade(ServerPlayer p) {
		Moves.buff(p, MobEffects.INVISIBILITY, 8, 0);
		Moves.buff(p, MobEffects.SPEED, 8, 2);
		blindMobs(p, 16.0);
		Moves.burst(p.level(), ParticleTypes.SOUL, p.position().add(0.0, 1.0, 0.0), 1.0);
		Moves.sound(p, SoundEvents.PHANTOM_SWOOP, 0.6);
		return true;
	}

	public static boolean dread(ServerPlayer p) {
		blindMobs(p, 9.0);
		Moves.nova(p, p.position(), 9.0, ParticleTypes.SCULK_SOUL, Strike.of(6).push(0.9, 0.2)
				.status(MobEffects.DARKNESS, 6, 0).status(MobEffects.WITHER, 4, 1));
		Moves.sound(p, SoundEvents.SOUL_ESCAPE.value(), 0.5);
		return true;
	}

	// ---- Honey: sticky ----

	public static boolean stickyGlob(ServerPlayer p) {
		Moves.shoot(p, p.getLookAngle(), ParticleTypes.FALLING_HONEY, 1.2, 0.03, 2.5,
				Strike.of(4).status(MobEffects.SLOWNESS, 5, 3));
		Moves.sound(p, SoundEvents.SLIME_ATTACK, 1.2);
		return true;
	}

	public static boolean sugarRush(ServerPlayer p) {
		Moves.buff(p, MobEffects.SPEED, 10, 2);
		Moves.buff(p, MobEffects.REGENERATION, 6, 1);
		Moves.sound(p, SoundEvents.SLIME_JUMP, 1.6);
		return true;
	}

	public static boolean angrySwarm(ServerPlayer p) {
		ActiveEffects.run(p, age -> {
			// Follows the player instead of staying in one place.
			if (age % 10 == 0) {
				Moves.nova(p, p.position(), 5.0, ParticleTypes.FALLING_NECTAR, Strike.of(3).status(MobEffects.POISON, 3, 0));
				Moves.sound(p, SoundEvents.BEE_LOOP_AGGRESSIVE, 1.2);
			}

			return age < 80;
		});
		return true;
	}

	// ---- Magnet: positioning ----

	public static boolean railSpike(ServerPlayer p) {
		Moves.beam(p, 50.0, 0.25, ParticleTypes.SCRAPE, Strike.of(10));
		Moves.sound(p, SoundEvents.LIGHTNING_BOLT_IMPACT, 2.0);
		return true;
	}

	public static boolean grapple(ServerPlayer p) {
		Vec3 path = Targeting.aim(p, 30.0).subtract(p.position());

		if (path.length() < 3.0) {
			return false;
		}

		Moves.dash(p, path.scale(Math.min(3.0, path.length() * 0.16) / path.length()).add(0.0, 0.3, 0.0),
				ParticleTypes.SCRAPE, Strike.of(3));
		Moves.sound(p, SoundEvents.LODESTONE_COMPASS_LOCK, 1.4);
		return true;
	}

	public static boolean polarity(ServerPlayer p) {
		Moves.nova(p, p.position(), 12.0, ParticleTypes.ELECTRIC_SPARK, Strike.of(4).push(-1.5, 0.3));

		// Loose items come along too.
		for (ItemEntity item : p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(12.0), i -> true)) {
			item.teleportTo(p.getX(), p.getY() + 0.5, p.getZ());
		}

		Moves.sound(p, SoundEvents.LODESTONE_COMPASS_LOCK, 0.5);
		return true;
	}

	// ---- Rift: distance ----

	public static boolean riftLance(ServerPlayer p) {
		Moves.beam(p, 32.0, 0.9, ParticleTypes.REVERSE_PORTAL, Strike.of(12).status(MobEffects.WEAKNESS, 5, 1));
		Moves.sound(p, SoundEvents.CHORUS_FRUIT_TELEPORT, 0.6);
		return true;
	}

	public static boolean farStep(ServerPlayer p) {
		if (!Moves.blink(p, 40.0, ParticleTypes.REVERSE_PORTAL)) {
			return false;
		}

		Moves.sound(p, SoundEvents.CHORUS_FRUIT_TELEPORT, 1.0);
		return true;
	}

	/** Scatters everything nearby to random places around the player. */
	public static boolean scatter(ServerPlayer p) {
		ServerLevel level = p.level();

		for (LivingEntity target : Targeting.inSphere(p, level, p.position(), 9.0)) {
			Strike.of(8).status(MobEffects.NAUSEA, 6, 0).apply(p, target, p.position());
			double angle = p.getRandom().nextDouble() * Math.PI * 2.0;
			Vec3 spot = p.position().add(Math.cos(angle) * 14.0, 2.0, Math.sin(angle) * 14.0);

			if (level.noCollision(target, target.getBoundingBox().move(spot.subtract(target.position())))
					&& level.getWorldBorder().isWithinBounds(spot)) {
				Moves.burst(level, ParticleTypes.REVERSE_PORTAL, target.position(), 1.0);
				target.teleportTo(spot.x, spot.y, spot.z);
			}
		}

		Moves.nova(p, p.position(), 9.0, ParticleTypes.PORTAL, Strike.of(0));
		Moves.sound(p, SoundEvents.CHORUS_FRUIT_TELEPORT, 0.4);
		return true;
	}

	// ---- Aurora: support and flight ----

	public static boolean ribbon(ServerPlayer p) {
		Moves.beam(p, 28.0, 0.7, ParticleTypes.GLOW, Strike.of(8).status(MobEffects.GLOWING, 8, 0));
		Moves.sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0);
		return true;
	}

	public static boolean skyWalk(ServerPlayer p) {
		Moves.sound(p, SoundEvents.CONDUIT_ACTIVATE, 1.4);
		return hover(p);
	}

	public static boolean dawn(ServerPlayer p) {
		Moves.healAround(p, 9.0, 10.0F, ParticleTypes.GLOW);
		ServerLevel level = p.level();
		Moves.nova(p, p.position(), 9.0, ParticleTypes.GLOW, Strike.of(4).push(0.8, 0.2));

		// Undead take a second, heavier hit.
		for (LivingEntity target : Targeting.inSphere(p, level, p.position(), 9.0)) {
			if (target.isInvertedHealAndHarm()) {
				Strike.of(16).fire(5).apply(p, target, p.position());
			}
		}

		Moves.sound(p, SoundEvents.TOTEM_USE, 1.6);
		return true;
	}

	// ---- Dice: luck ----

	private static final List<ParticleOptions> DICE_PARTICLES = List.of(ParticleTypes.POOF, ParticleTypes.CRIT,
			ParticleTypes.NOTE, ParticleTypes.FLAME, ParticleTypes.WITCH, ParticleTypes.TOTEM_OF_UNDYING);

	private static int rollDie(ServerPlayer p) {
		int roll = 1 + p.getRandom().nextInt(6);
		Moves.burst(p.level(), DICE_PARTICLES.get(roll - 1), p.position().add(0.0, 2.2, 0.0), 0.6);
		Moves.sound(p, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.5 + roll * 0.2);
		return roll;
	}

	public static boolean loadedShot(ServerPlayer p) {
		int roll = rollDie(p);
		Moves.shoot(p, p.getLookAngle(), DICE_PARTICLES.get(roll - 1), 1.7, 0.0, roll == 6 ? 4.0 : 0.0, Strike.of(roll * 3));
		return true;
	}

	public static boolean houseRules(ServerPlayer p) {
		List<Holder<MobEffect>> prizes = List.of(MobEffects.SPEED, MobEffects.JUMP_BOOST, MobEffects.HASTE,
				MobEffects.RESISTANCE, MobEffects.STRENGTH, MobEffects.REGENERATION);
		int roll = rollDie(p);
		Moves.buff(p, prizes.get(roll - 1), 12, 1);
		return true;
	}

	public static boolean allIn(ServerPlayer p) {
		int first = rollDie(p);
		int second = rollDie(p);
		// Doubles hit twice as hard.
		int damage = (first + second) * (first == second ? 2 : 1);
		Moves.nova(p, p.position(), 3.0 + first, DICE_PARTICLES.get(second - 1), Strike.of(damage).push(0.7, 0.3));
		return true;
	}

	// ---- Bounce: springy ----

	public static boolean rubberShot(ServerPlayer p) {
		Moves.shoot(p, p.getLookAngle(), ParticleTypes.ITEM_SLIME, 1.6, 0.02, 0.0, Strike.of(4).push(2.2, 0.6));
		Moves.sound(p, SoundEvents.SLIME_ATTACK, 1.0);
		return true;
	}

	public static boolean superJump(ServerPlayer p) {
		Moves.dash(p, forward(p, 0.5, 2.0), ParticleTypes.ITEM_SLIME, Strike.of(0));
		Moves.sound(p, SoundEvents.SLIME_JUMP, 0.6);
		return true;
	}

	/** Slams down; the shockwave comes when the player lands. */
	public static boolean bellyFlop(ServerPlayer p) {
		Targeting.push(p, new Vec3(0.0, p.onGround() ? 0.9 : -1.8, 0.0));
		ActiveEffects.run(p, age -> {
			if (age == 10) {
				Targeting.push(p, new Vec3(0.0, -1.8, 0.0));
			}

			if (age > 3 && p.onGround() || age >= 60) {
				Moves.nova(p, p.position(), 6.0, ParticleTypes.ITEM_SLIME, Strike.of(9).push(1.2, 0.8));
				Moves.sound(p, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.4);
				return false;
			}

			return true;
		});
		return true;
	}

	// ---- Lantern: light and safety ----

	public static boolean lampThrow(ServerPlayer p) {
		Moves.shoot(p, p.getLookAngle(), ParticleTypes.GLOW, 1.3, 0.03, 2.5, Strike.of(5).fire(3).status(MobEffects.GLOWING, 8, 0));
		Moves.sound(p, SoundEvents.FIRECHARGE_USE, 1.8);
		return true;
	}

	/** Leaves a lit circle that heals the player while they stand in it. */
	public static boolean safeLight(ServerPlayer p) {
		Vec3 center = p.position();
		ActiveEffects.run(p, age -> {
			if (age % 20 == 0) {
				Moves.nova(p, center, 4.0, ParticleTypes.GLOW, Strike.of(0).push(0.8, 0.2));

				if (p.position().distanceTo(center) <= 4.0) {
					p.heal(3.0F);
				}
			}

			return age < 100;
		});
		Moves.sound(p, SoundEvents.BEACON_ACTIVATE, 1.2);
		return true;
	}

	public static boolean flashburst(ServerPlayer p) {
		blindMobs(p, 9.0);
		Moves.nova(p, p.position(), 9.0, ParticleTypes.FIREWORK, Strike.of(4)
				.status(MobEffects.BLINDNESS, 5, 0).status(MobEffects.GLOWING, 10, 0));
		Moves.sound(p, SoundEvents.FIREWORK_ROCKET_LAUNCH, 1.8);
		return true;
	}

	// ---- Needle: many small hits ----

	public static boolean needleRain(ServerPlayer p) {
		ActiveEffects.run(p, age -> {
			// Waves are spaced so that each can hurt the same target again.
			if (age % 11 == 0) {
				Moves.volley(p, 5, 4.0, ParticleTypes.CRIT, 2.0, 0.0, 0.0, Strike.of(4));
				Moves.sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 1.8);
			}

			return age < 22;
		});
		return true;
	}

	public static boolean pinCushion(ServerPlayer p) {
		ActiveEffects.run(p, age -> {
			if (age % 10 == 0) {
				Moves.nova(p, p.position(), 2.5, ParticleTypes.CRIT, Strike.of(3).push(0.5, 0.1));
			}

			return age < 120;
		});
		Moves.sound(p, SoundEvents.ANVIL_LAND, 1.8);
		return true;
	}

	public static boolean longStitch(ServerPlayer p) {
		Moves.beam(p, 28.0, 0.4, ParticleTypes.ENCHANTED_HIT, Strike.of(6).push(-1.6, 0.35));
		Moves.sound(p, SoundEvents.SPIDER_AMBIENT, 1.6);
		return true;
	}

	// ---- Ink: hiding ----

	public static boolean inkBlot(ServerPlayer p) {
		Moves.shoot(p, p.getLookAngle(), ParticleTypes.SQUID_INK, 1.4, 0.03, 2.0, Strike.of(4).status(MobEffects.BLINDNESS, 4, 0));
		Moves.sound(p, SoundEvents.SLIME_ATTACK, 0.8);
		return true;
	}

	/** Jumps backwards out of a fight, unseen. */
	public static boolean slipAway(ServerPlayer p) {
		blindMobs(p, 10.0);
		Moves.dash(p, forward(p, -1.4, 0.4), ParticleTypes.SQUID_INK, Strike.of(0));
		Moves.buff(p, MobEffects.INVISIBILITY, 5, 0);
		Moves.sound(p, SoundEvents.GENERIC_SPLASH, 0.7);
		return true;
	}

	public static boolean spilledSea(ServerPlayer p) {
		Moves.zone(p, Targeting.aim(p, 18.0), 6.0, 5, 0.0, ParticleTypes.GLOW_SQUID_INK, Strike.of(2)
				.status(MobEffects.SLOWNESS, 2, 2).status(MobEffects.BLINDNESS, 2, 0));
		Moves.sound(p, SoundEvents.GENERIC_SPLASH, 0.4);
		return true;
	}

	// ---- Pepper: hot and fast ----

	public static boolean hotBreath(ServerPlayer p) {
		Moves.beam(p, 7.0, 1.6, ParticleTypes.SMALL_FLAME, Strike.of(5).fire(6));
		Moves.sound(p, SoundEvents.FIRECHARGE_USE, 1.6);
		return true;
	}

	public static boolean spiceRush(ServerPlayer p) {
		Moves.buff(p, MobEffects.SPEED, 7, 3);
		Moves.buff(p, MobEffects.STRENGTH, 7, 0);
		Moves.sound(p, SoundEvents.LAVA_POP, 1.6);
		return true;
	}

	public static boolean fever(ServerPlayer p) {
		Moves.nova(p, p.position(), 6.0, ParticleTypes.SMALL_FLAME, Strike.of(5).fire(5)
				.status(MobEffects.NAUSEA, 6, 0).status(MobEffects.HUNGER, 8, 2));
		Moves.sound(p, SoundEvents.LAVA_EXTINGUISH, 1.4);
		return true;
	}

	// ---- Anchor: nobody leaves ----

	public static boolean chainHaul(ServerPlayer p) {
		Moves.beam(p, 22.0, 0.7, ParticleTypes.WAX_OFF, Strike.of(6).push(-2.2, 0.4).status(MobEffects.SLOWNESS, 3, 2));
		Moves.sound(p, SoundEvents.ANVIL_LAND, 1.2);
		return true;
	}

	public static boolean moored(ServerPlayer p) {
		Moves.buff(p, MobEffects.RESISTANCE, 4, 3);
		Moves.buff(p, MobEffects.SLOWNESS, 4, 3);
		p.heal(6.0F);
		Moves.sound(p, SoundEvents.ANVIL_LAND, 0.4);
		return true;
	}

	public static boolean shipwreck(ServerPlayer p) {
		Vec3 spot = Targeting.aim(p, 22.0);
		Targeting.drawLine(p.level(), ParticleTypes.WAX_OFF, spot.add(0.0, 12.0, 0.0), spot, 0.3, 0.3);
		Moves.nova(p, spot, 6.0, ParticleTypes.SPLASH, Strike.of(10).status(MobEffects.SLOWNESS, 5, 3));
		Moves.sound(p, SoundEvents.MACE_SMASH_GROUND_HEAVY, 0.6);
		return true;
	}

	// ---- Moth: drawn to light ----

	public static boolean dustCloud(ServerPlayer p) {
		Moves.zone(p, Targeting.aim(p, 16.0), 5.0, 4, 0.0, ParticleTypes.WHITE_ASH, Strike.of(2)
				.status(MobEffects.WEAKNESS, 4, 1).status(MobEffects.BLINDNESS, 2, 0));
		Moves.sound(p, SoundEvents.PHANTOM_SWOOP, 1.6);
		return true;
	}

	public static boolean nightFlight(ServerPlayer p) {
		Moves.sound(p, SoundEvents.PHANTOM_SWOOP, 1.2);
		return hover(p);
	}

	/** Flies straight to the nearest enemy, however they are hiding. */
	public static boolean drawnToFlame(ServerPlayer p) {
		LivingEntity target = Moves.closest(Targeting.inSphere(p, p.level(), p.position(), 20.0), p.position());

		if (target == null || !Moves.moveTo(p, target.position().add(0.0, 0.1, 0.0), ParticleTypes.WHITE_ASH)) {
			return false;
		}

		Strike.of(9).status(MobEffects.GLOWING, 6, 0).apply(p, target, p.position());
		Moves.sound(p, SoundEvents.PHANTOM_SWOOP, 0.8);
		return true;
	}

	// ---- Bell: calm and silence ----

	public static boolean toll(ServerPlayer p) {
		Moves.shoot(p, p.getLookAngle(), ParticleTypes.NOTE, 0.9, 0.0, 3.5, Strike.of(6).status(MobEffects.WEAKNESS, 4, 0));
		Moves.sound(p, SoundEvents.BELL_BLOCK, 1.0);
		return true;
	}

	/** Removes every effect, good or bad. The roster's own effects return within two seconds. */
	public static boolean clearTone(ServerPlayer p) {
		p.removeAllEffects();
		p.clearFire();
		p.heal(6.0F);
		Moves.burst(p.level(), ParticleTypes.END_ROD, p.position().add(0.0, 1.0, 0.0), 1.0);
		Moves.sound(p, SoundEvents.BELL_BLOCK, 1.8);
		return true;
	}

	public static boolean greatSilence(ServerPlayer p) {
		blindMobs(p, 11.0);
		Moves.nova(p, p.position(), 11.0, ParticleTypes.END_ROD, Strike.of(3)
				.status(MobEffects.WEAKNESS, 6, 2).status(MobEffects.MINING_FATIGUE, 6, 2).status(MobEffects.SLOWNESS, 6, 1));
		Moves.sound(p, SoundEvents.BELL_BLOCK, 0.4);
		return true;
	}

	// ---- Feast: food ----

	public static boolean pieToss(ServerPlayer p) {
		Moves.shoot(p, p.getLookAngle(), ParticleTypes.POOF, 1.3, 0.04, 1.5, Strike.of(5)
				.status(MobEffects.BLINDNESS, 2, 0).status(MobEffects.SLOWNESS, 3, 1));
		Moves.sound(p, SoundEvents.SLIME_ATTACK, 1.6);
		return true;
	}

	public static boolean secondHelping(ServerPlayer p) {
		Moves.healAround(p, 6.0, 6.0F, ParticleTypes.HEART);
		Moves.buff(p, MobEffects.ABSORPTION, 15, 1);
		p.getFoodData().eat(8, 0.8F);
		Moves.sound(p, SoundEvents.PLAYER_LEVELUP, 1.6);
		return true;
	}

	public static boolean foodFight(ServerPlayer p) {
		ActiveEffects.run(p, age -> {
			if (age % 4 == 0) {
				Vec3 wobble = new Vec3(p.getRandom().nextDouble() - 0.5, p.getRandom().nextDouble() * 0.3,
						p.getRandom().nextDouble() - 0.5).scale(0.4);
				Moves.shoot(p, p.getLookAngle().add(wobble), ParticleTypes.POOF, 1.2, 0.04, 1.8, Strike.of(5).push(0.5, 0.3));
				Moves.sound(p, SoundEvents.SLIME_JUMP, 1.0 + p.getRandom().nextDouble());
			}

			return age < 40;
		});
		return true;
	}

	// ---- Leech: health for power ----

	public static boolean drain(ServerPlayer p) {
		int hits = Moves.beam(p, 8.0, 1.0, ParticleTypes.DAMAGE_INDICATOR, Strike.of(6));
		p.heal(Math.min(9.0F, hits * 3.0F));
		Moves.sound(p, SoundEvents.SPIDER_AMBIENT, 0.8);
		return true;
	}

	/** Costs three hearts, and never the last ones. */
	public static boolean bloodPact(ServerPlayer p) {
		if (p.getHealth() <= 8.0F) {
			return false;
		}

		p.setHealth(p.getHealth() - 6.0F);
		Moves.buff(p, MobEffects.STRENGTH, 10, 2);
		Moves.buff(p, MobEffects.SPEED, 10, 1);
		Moves.burst(p.level(), ParticleTypes.DAMAGE_INDICATOR, p.position().add(0.0, 1.0, 0.0), 1.0);
		Moves.sound(p, SoundEvents.RAVAGER_ROAR, 0.7);
		return true;
	}

	public static boolean badHarvest(ServerPlayer p) {
		int hits = Moves.nova(p, p.position(), 7.0, ParticleTypes.DAMAGE_INDICATOR, Strike.of(5).status(MobEffects.WITHER, 5, 1));
		p.heal(Math.min(12.0F, hits * 3.0F));
		Moves.sound(p, SoundEvents.WITHER_SHOOT, 0.7);
		return true;
	}

	// ---- Puppet: control ----

	public static boolean strings(ServerPlayer p) {
		Moves.beam(p, 24.0, 0.7, ParticleTypes.ITEM_COBWEB, Strike.of(6).status(MobEffects.LEVITATION, 2, 2));
		Moves.sound(p, SoundEvents.SPIDER_AMBIENT, 1.8);
		return true;
	}

	/** Leaves a puff of cloth behind while the player reappears somewhere ahead, unseen. */
	public static boolean understudy(ServerPlayer p) {
		if (!Moves.blink(p, 12.0, ParticleTypes.POOF)) {
			return false;
		}

		blindMobs(p, 20.0);
		Moves.buff(p, MobEffects.INVISIBILITY, 6, 0);
		Moves.sound(p, SoundEvents.ILLUSIONER_MIRROR_MOVE, 1.6);
		return true;
	}

	/** Turns nearby mobs against each other. Players just take the damage. */
	public static boolean puppetShow(ServerPlayer p) {
		List<LivingEntity> targets = Targeting.inSphere(p, p.level(), p.position(), 14.0);

		if (targets.isEmpty()) {
			return false;
		}

		for (int i = 0; i < targets.size(); i++) {
			LivingEntity target = targets.get(i);
			LivingEntity next = targets.get((i + 1) % targets.size());
			Strike.of(5).status(MobEffects.GLOWING, 6, 0).apply(p, target, p.position());
			Targeting.drawLine(p.level(), ParticleTypes.ITEM_COBWEB, target.position().add(0.0, 6.0, 0.0),
					target.position().add(0.0, 1.0, 0.0), 0.4, 0.0);

			if (target instanceof Mob mob) {
				mob.setTarget(next == target ? null : next);
			}
		}

		Moves.sound(p, SoundEvents.EVOKER_CAST_SPELL, 0.8);
		return true;
	}

	// ---- Eclipse: dark, then bright ----

	public static boolean crescent(ServerPlayer p) {
		Moves.volley(p, 3, 14.0, ParticleTypes.WITCH, 1.5, 0.0, 2.0, Strike.of(7));
		Moves.sound(p, SoundEvents.PHANTOM_SWOOP, 0.5);
		return true;
	}

	public static boolean umbraWalk(ServerPlayer p) {
		if (!Moves.blink(p, 18.0, ParticleTypes.WITCH)) {
			return false;
		}

		Moves.buff(p, MobEffects.INVISIBILITY, 3, 0);
		Moves.buff(p, MobEffects.STRENGTH, 5, 1);
		Moves.sound(p, SoundEvents.ENDERMAN_TELEPORT, 1.4);
		return true;
	}

	public static boolean totality(ServerPlayer p) {
		Vec3 center = Targeting.aim(p, 20.0);
		Moves.zone(p, center, 8.0, 3, 0.0, ParticleTypes.WITCH, Strike.of(2).status(MobEffects.DARKNESS, 4, 0));
		ActiveEffects.run(p, age -> {
			if (age < 65) {
				return true;
			}

			Moves.nova(p, center, 9.0, ParticleTypes.END_ROD, Strike.of(12).fire(3).status(MobEffects.GLOWING, 6, 0));
			Moves.sound(p, SoundEvents.BEACON_POWER_SELECT, 0.6);
			return false;
		});
		return true;
	}

	// ---- Totem: old spirits ----

	public static boolean carvedCharge(ServerPlayer p) {
		Moves.dash(p, forward(p, 1.9, 0.2), ParticleTypes.TOTEM_OF_UNDYING, Strike.of(9).push(1.2, 0.5));
		Moves.sound(p, SoundEvents.RAVAGER_ROAR, 1.3);
		return true;
	}

	public static boolean spiritWard(ServerPlayer p) {
		Moves.buff(p, MobEffects.ABSORPTION, 12, 3);
		Moves.buff(p, MobEffects.RESISTANCE, 12, 1);
		Moves.buff(p, MobEffects.FIRE_RESISTANCE, 12, 0);
		Moves.sound(p, SoundEvents.TOTEM_USE, 1.2);
		return true;
	}

	/** Four pulses that follow the player: each hurts enemies and heals the player. */
	public static boolean ancestors(ServerPlayer p) {
		ActiveEffects.run(p, age -> {
			if (age % 25 == 0) {
				Moves.nova(p, p.position(), 7.0, ParticleTypes.TOTEM_OF_UNDYING, Strike.of(5).push(0.6, 0.3));
				p.heal(3.0F);
				Moves.sound(p, SoundEvents.TOTEM_USE, 0.8 + age / 100.0);
			}

			return age < 99;
		});
		return true;
	}

	// ---- Paradox: things that already happened ----

	/** The second, bigger hit arrives after a moment, wherever the target has gone. */
	public static boolean causeAndEffect(ServerPlayer p) {
		Vec3 eye = p.getEyePosition();
		List<LivingEntity> targets = Targeting.inLine(p, eye, Targeting.aim(p, 28.0), 0.6);
		Moves.beam(p, 28.0, 0.6, ParticleTypes.ENCHANT, Strike.of(4));
		ActiveEffects.run(p, age -> {
			if (age < 30) {
				return true;
			}

			for (LivingEntity target : targets) {
				if (target.level() == p.level() && Targeting.canHit(p, target)) {
					Moves.burst(p.level(), ParticleTypes.EXPLOSION, target.position().add(0.0, 1.0, 0.0), 0.2);
					Strike.of(14).push(0.4, 0.6).apply(p, target, p.position());
				}
			}

			return false;
		});
		Moves.sound(p, SoundEvents.EVOKER_CAST_SPELL, 1.4);
		return true;
	}

	/** Vanishes to a random spot nearby and leaves a blast where the player was. */
	public static boolean elsewhere(ServerPlayer p) {
		Vec3 start = p.position();

		for (int attempt = 0; attempt < 24; attempt++) {
			double angle = p.getRandom().nextDouble() * Math.PI * 2.0;
			double distance = 8.0 + p.getRandom().nextDouble() * 8.0;
			Vec3 spot = start.add(Math.cos(angle) * distance, attempt % 6, Math.sin(angle) * distance);

			if (Moves.moveTo(p, spot, ParticleTypes.REVERSE_PORTAL)) {
				Moves.nova(p, start, 5.0, ParticleTypes.ENCHANT, Strike.of(8).push(0.9, 0.4));
				Moves.sound(p, SoundEvents.CHORUS_FRUIT_TELEPORT, 1.6);
				return true;
			}
		}

		return false;
	}

	/** Takes a third of each target's current health, so it is strongest at the start of a fight. */
	public static boolean unmake(ServerPlayer p) {
		for (LivingEntity target : Targeting.inSphere(p, p.level(), p.position(), 9.0)) {
			Strike.of(Math.min(30.0, 4.0 + target.getHealth() / 3.0)).apply(p, target, p.position());
			Targeting.push(target, Vec3.ZERO);
		}

		Moves.nova(p, p.position(), 9.0, ParticleTypes.ENCHANT, Strike.of(0).status(MobEffects.SLOWNESS, 3, 3));
		Moves.sound(p, SoundEvents.WARDEN_SONIC_BOOM, 0.5);
		return true;
	}

	// ---- Titan: size ----

	/** A shockwave that walks forward along the ground. */
	public static boolean giantStep(ServerPlayer p) {
		Vec3 look = p.getLookAngle();
		Vec3 flat = new Vec3(look.x, 0.0, look.z);
		Vec3 direction = flat.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : flat.normalize();
		Vec3 start = p.position();
		ActiveEffects.run(p, age -> {
			if (age % 4 == 0) {
				Moves.nova(p, start.add(direction.scale(3.0 + age * 0.75)), 3.0, ParticleTypes.EXPLOSION, Strike.of(9).push(0.3, 0.7));
				Moves.sound(p, SoundEvents.MACE_SMASH_GROUND_HEAVY, 0.7);
			}

			return age < 20;
		});
		return true;
	}

	public static boolean mountainLeap(ServerPlayer p) {
		Moves.dash(p, forward(p, 1.0, 1.6), ParticleTypes.POOF, Strike.of(0));
		ActiveEffects.run(p, age -> {
			if (age > 5 && p.onGround()) {
				Moves.nova(p, p.position(), 8.0, ParticleTypes.EXPLOSION, Strike.of(13).push(1.2, 0.7));
				Moves.sound(p, SoundEvents.MACE_SMASH_GROUND_HEAVY, 0.5);
				return false;
			}

			return age < 100;
		});
		return true;
	}

	public static boolean earthshaker(ServerPlayer p) {
		Moves.nova(p, p.position(), 14.0, ParticleTypes.POOF, Strike.of(16).push(0.3, 1.0).status(MobEffects.SLOWNESS, 4, 2));
		Moves.sound(p, SoundEvents.GENERIC_EXPLODE.value(), 0.4);
		return true;
	}

	// ---- God ----

	public static boolean smite(ServerPlayer p) {
		Vec3 spot = Targeting.aim(p, 64.0);
		Moves.lightning(p.level(), spot);
		Moves.nova(p, spot.add(0.0, -1.0, 0.0), 5.0, ParticleTypes.ELECTRIC_SPARK, Strike.of(40).fire(5));
		return true;
	}

	public static boolean omnipresence(ServerPlayer p) {
		if (!Moves.blink(p, 80.0, ParticleTypes.END_ROD)) {
			return false;
		}

		Moves.sound(p, SoundEvents.TOTEM_USE, 1.8);
		return true;
	}

	public static boolean judgement(ServerPlayer p) {
		ServerLevel level = p.level();
		List<LivingEntity> targets = Targeting.inSphere(p, level, p.position(), 24.0);

		for (LivingEntity target : targets.subList(0, Math.min(16, targets.size()))) {
			Moves.lightning(level, target.position());
		}

		Moves.nova(p, p.position(), 24.0, ParticleTypes.END_ROD, Strike.of(60).push(1.0, 0.8));
		Moves.healAround(p, 24.0, 20.0F, ParticleTypes.HEART);
		Moves.sound(p, SoundEvents.ENDER_DRAGON_GROWL, 1.0);
		return true;
	}
}
