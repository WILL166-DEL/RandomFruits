package com.randomfruits.fruit;

import java.util.Locale;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;

import com.randomfruits.RandomFruitsMod;
import com.randomfruits.ability.FruitAbilities;
import com.randomfruits.config.ModConfig;
import com.randomfruits.deathmatch.Deathmatch;

/** Server-side owner of every player's fruit, cooldowns, passive effects, flight and HUD. */
public final class FruitManager {
	private static final int HUD_INTERVAL = 5;
	private static final int PASSIVE_INTERVAL = 40;
	private static final int PASSIVE_DURATION = 100;
	private static final double LIGHT_FLIGHT_SPEED = 1.6;

	private static final AttachmentType<FruitState> STATE = AttachmentRegistry.create(
			RandomFruitsMod.id("fruit_state"),
			builder -> builder.persistent(FruitState.CODEC).copyOnDeath());

	private FruitManager() {
	}

	/** Loads this class so the attachment type is registered during mod start-up. */
	public static void init() {
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
			if (!(entity instanceof ServerPlayer player)) {
				return true;
			}

			// The void and /kill still work, so a god can never get stuck.
			if (isGod(player) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
				return false;
			}

			FruitType type = state(player).fruit();
			return type == null || !type.fallProof() || !source.is(DamageTypeTags.IS_FALL);
		});
		ServerPlayerEvents.LEAVE.register(FruitAbilities::forget);
	}

	/** Gods are mortal during a deathmatch; otherwise nobody else could ever win one. */
	public static boolean isGod(ServerPlayer player) {
		return state(player).fruit() == FruitType.GOD && !Deathmatch.isContestant(player);
	}

	public static float damageScale(ServerPlayer player) {
		return state(player).fruit() == FruitType.GOD && Deathmatch.isContestant(player) ? 0.25F : 1.0F;
	}

	/** Takes away a god's endless flight, for a match or when the power is replaced. */
	public static void grounded(ServerPlayer player) {
		if (state(player).fruit() == FruitType.GOD) {
			setFlightAllowed(player, false);
		}
	}

	public static FruitState state(ServerPlayer player) {
		return player.getAttachedOrElse(STATE, FruitState.NONE);
	}

	private static void save(ServerPlayer player, FruitState state) {
		player.setAttached(STATE, state);
	}

	/** One clock for all dimensions, saved with the world. */
	private static long now(ServerPlayer player) {
		return player.level().getServer().overworld().getGameTime();
	}

	public static void eat(ServerPlayer player, FruitType type) {
		FruitState old = state(player);

		if (old.flightEndsAt() != 0L) {
			setFlightAllowed(player, false);
		}

		grounded(player);
		FruitAbilities.forget(player);
		save(player, old.withFruit(type));
		applyPassive(player, type);

		ServerLevel level = player.level();
		level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + 1.0, player.getZ(),
				40, 0.5, 0.8, 0.5, 0.2);
		level.playSound(null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 0.8F);

		FruitType previous = old.fruit();

		if (previous != null && previous != type) {
			player.sendSystemMessage(Component.translatable("message.randomfruits.replaced",
					previous.displayName(), type.displayName()));
		} else {
			player.sendSystemMessage(Component.translatable("message.randomfruits.gained", type.displayName()));
		}
	}

	/** Entry point for the network packet. Nothing sent by the client is trusted. */
	public static void useAbility(ServerPlayer player, int slot) {
		if (slot < 0 || slot >= FruitType.SLOT_COUNT || !player.isAlive() || player.isSpectator()) {
			return;
		}

		FruitState state = state(player);
		FruitType type = state.fruit();

		if (type == null || !type.hasAbility(slot)) {
			return;
		}

		long now = now(player);

		// The HUD already shows the remaining time, so a blocked press needs no message.
		if (state.remaining(slot, now, type.cooldown(slot)) > 0L) {
			return;
		}

		if (type.ability(slot).action().test(player)) {
			// Read the state again: starting a flight has just changed it.
			save(player, state(player).withReadyAt(slot, now + type.cooldown(slot)));
		}
	}

	public static void startFlight(ServerPlayer player, int ticks, boolean hover) {
		save(player, state(player).withFlightEndsAt(now(player) + ticks));
		setFlightAllowed(player, true);

		if (hover && !player.isCreative()) {
			player.getAbilities().flying = true;
			player.onUpdateAbilities();
		}
	}

	public static void cancelFlight(ServerPlayer player) {
		FruitState state = state(player);

		if (state.flightEndsAt() != 0L) {
			setFlightAllowed(player, false);
			save(player, state.withFlightEndsAt(0L));
		}
	}

	private static void setFlightAllowed(ServerPlayer player, boolean allowed) {
		// Creative and spectator players own their flight; never take it away from them.
		if (player.isCreative() || player.isSpectator()) {
			return;
		}

		player.getAbilities().mayfly = allowed;

		if (!allowed) {
			player.getAbilities().flying = false;
		}

		player.onUpdateAbilities();
	}

	public static void tick(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			FruitState state = state(player);
			FruitType type = state.fruit();

			if (type == null || !player.isAlive()) {
				continue;
			}

			long now = now(player);

			if (state.flightEndsAt() != 0L) {
				tickFlight(player, state, type, now);
			}

			if (type == FruitType.GOD && isGod(player) && !player.getAbilities().mayfly) {
				setFlightAllowed(player, true);
			}

			if (type == FruitType.CLOCKWORK && player.tickCount % 10 == 0) {
				FruitAbilities.remember(player);
			}

			if (player.tickCount % PASSIVE_INTERVAL == 0) {
				applyPassive(player, type);
			}

			if (ModConfig.get().showCooldownHud && player.tickCount % HUD_INTERVAL == 0) {
				player.sendOverlayMessage(hud(state, type, now));
			}
		}
	}

	private static void tickFlight(ServerPlayer player, FruitState state, FruitType type, long now) {
		long left = state.flightEndsAt() - now;

		// The upper bound guards against a world clock that was moved backwards.
		if (left <= 0L || left > FruitAbilities.LONG_FLIGHT_TICKS) {
			cancelFlight(player);
			player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100, 0, true, false, true));
			return;
		}

		// Something else (a respawn, a game mode change) may have reset the permission.
		if (!player.getAbilities().mayfly) {
			setFlightAllowed(player, true);
		}

		ServerLevel level = player.level();

		if (type.flightTrail() != null) {
			level.sendParticles(type.flightTrail(), player.getX(), player.getY() + 0.3, player.getZ(),
					4, 0.2, 0.2, 0.2, 0.02);
		}

		if (type.fliesForward()) {
			player.setDeltaMovement(player.getLookAngle().scale(LIGHT_FLIGHT_SPEED));
			player.syncVelocity = true;
		}
	}

	private static void applyPassive(ServerPlayer player, FruitType type) {
		boolean mortalGod = type == FruitType.GOD && !isGod(player);

		for (FruitType.Passive passive : type.passives()) {
			player.addEffect(new MobEffectInstance(passive.effect(), PASSIVE_DURATION,
					mortalGod ? 0 : passive.amplifier(), true, false, true));
		}
	}

	private static Component hud(FruitState state, FruitType type, long now) {
		MutableComponent line = Component.empty().append(type.displayName());

		for (int slot = 0; slot < FruitType.SLOT_COUNT; slot++) {
			if (!type.hasAbility(slot)) {
				continue;
			}

			long remaining = state.remaining(slot, now, type.cooldown(slot));
			String status = remaining <= 0L
					? "\u2714"
					: String.format(Locale.ROOT, "%.1fs", remaining / 20.0);
			line.append(Component.literal("  [" + FruitType.KEY_NAMES[slot] + "] ").withStyle(ChatFormatting.WHITE));
			line.append(Component.literal(status)
					.withStyle(remaining <= 0L ? ChatFormatting.GREEN : ChatFormatting.RED));
		}

		return line;
	}
}
