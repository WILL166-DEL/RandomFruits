package com.randomfruits.ability;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import com.randomfruits.fruit.FruitManager;

/** What happens to one target when an ability hits it. Push is away from the origin; negative pulls. */
record Strike(float damage, float fireSeconds, double push, double lift, List<Status> statuses) {
	record Status(Holder<MobEffect> effect, int seconds, int amplifier) {
	}

	static Strike of(double damage) {
		return new Strike((float) damage, 0.0F, 0.0, 0.0, List.of());
	}

	Strike fire(double seconds) {
		return new Strike(damage, (float) seconds, push, lift, statuses);
	}

	Strike push(double strength, double up) {
		return new Strike(damage, fireSeconds, strength, up, statuses);
	}

	Strike status(Holder<MobEffect> effect, int seconds, int amplifier) {
		List<Status> all = new ArrayList<>(statuses);
		all.add(new Status(effect, seconds, amplifier));
		return new Strike(damage, fireSeconds, push, lift, List.copyOf(all));
	}

	void apply(ServerPlayer caster, LivingEntity target, Vec3 origin) {
		ServerLevel level = caster.level();

		if (damage > 0.0F) {
			target.hurtServer(level, level.damageSources().playerAttack(caster),
					damage * FruitManager.damageScale(caster));
		}

		if (fireSeconds > 0.0F) {
			target.igniteForSeconds(fireSeconds);
		}

		for (Status status : statuses) {
			target.addEffect(new MobEffectInstance(status.effect(), status.seconds() * 20, status.amplifier()), caster);
		}

		if (push != 0.0 || lift != 0.0) {
			Vec3 away = target.position().subtract(origin);
			Vec3 flat = new Vec3(away.x, 0.0, away.z);
			Vec3 direction = flat.lengthSqr() < 1.0E-4 ? Vec3.ZERO : flat.normalize();
			Targeting.push(target, new Vec3(direction.x * push, lift, direction.z * push));
		}
	}
}
