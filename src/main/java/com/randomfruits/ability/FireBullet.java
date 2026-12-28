package com.randomfruits.ability;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A fast fireball that explodes without breaking blocks. It keeps the vanilla
 * fireball entity type, so clients draw it without a custom renderer.
 */
final class FireBullet extends LargeFireball {
	private static final double SPEED = 1.8;
	private static final float DIRECT_DAMAGE = 6.0F;
	private static final float EXPLOSION_POWER = 2.0F;
	private static final int MAX_AGE_TICKS = 60;

	private final ServerPlayer caster;

	FireBullet(ServerLevel level, ServerPlayer caster, Vec3 direction) {
		super(level, caster, direction, 0);
		this.caster = caster;
		Vec3 start = caster.getEyePosition().add(direction);
		this.setPos(start.x, start.y, start.z);
		this.setDeltaMovement(direction.scale(SPEED));
	}

	@Override
	public void tick() {
		super.tick();

		if (this.tickCount > MAX_AGE_TICKS && this.isAlive()) {
			this.discard();
		}
	}

	@Override
	protected void onHit(HitResult hit) {
		// Deliberately replaces the vanilla explosion, which would destroy blocks.
		if (!(this.level() instanceof ServerLevel level)) {
			return;
		}

		if (hit instanceof EntityHitResult entityHit
				&& entityHit.getEntity() instanceof LivingEntity target
				&& Targeting.canHit(caster, target)) {
			target.hurtServer(level, level.damageSources().playerAttack(caster), DIRECT_DAMAGE);
			target.igniteForSeconds(4.0F);
		}

		// Passing the caster as the source keeps the blast from hurting them.
		Vec3 pos = hit.getLocation();
		level.explode(caster, pos.x, pos.y, pos.z, EXPLOSION_POWER, false, Level.ExplosionInteraction.NONE);
		this.discard();
	}

	/** Never written to disk: a reloaded one would come back as a normal, block-breaking fireball. */
	@Override
	public boolean shouldBeSaved() {
		return false;
	}
}
