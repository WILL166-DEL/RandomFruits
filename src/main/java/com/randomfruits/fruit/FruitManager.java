package com.randomfruits.fruit;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffect;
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
import com.randomfruits.network.AbilityPayload;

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

			return !source.is(DamageTypeTags.IS_FALL) || state(player).fruits().stream().noneMatch(FruitType::fallProof);
		});
		ServerPlayerEvents.LEAVE.register(FruitAbilities::forget);
	}

	/** Gods are mortal during a deathmatch; otherwise nobody else could ever win one. */
	public static boolean isGod(ServerPlayer player) {
		return state(player).owns(FruitType.GOD) && !Deathmatch.isContestant(player);
	}

	public static float damageScale(ServerPlayer player) {
		return state(player).fruit() == FruitType.GOD && Deathmatch.isContestant(player) ? 0.25F : 1.0F;
	}

	/** Takes away a god's endless flight, for a match or when the power is removed. */
	public static void grounded(ServerPlayer player) {
		if (state(player).owns(FruitType.GOD)) {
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

	/** Adds a fruit to the roster and selects it. */
	public static void eat(ServerPlayer player, FruitType type) {
		cancelFlight(player);
		save(player, state(player).withFruit(type));
		applyPassives(player);

		ServerLevel level = player.level();
		level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + 1.0, player.getZ(),
				40, 0.5, 0.8, 0.5, 0.2);
		level.playSound(null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 0.8F);
		player.sendSystemMessage(Component.translatable("message.randomfruits.gained",
				type.displayName(), state(player).fruits().size(), FruitType.values().length));
	}

	/** Puts an owned fruit on the ability keys. Returns false if the player does not have it. */
	public static boolean select(ServerPlayer player, FruitType type) {
		if (!state(player).owns(type)) {
			return false;
		}

		if (state(player).fruit() != type) {
			// A flight belongs to the fruit that started it.
			cancelFlight(player);
			save(player, state(player).withFruit(type));
			player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
					SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.5F, 1.4F);
		}

		return true;
	}

	/** Moves through the roster; step is 1 for the next power and -1 for the previous one. */
	public static void cycle(ServerPlayer player, int step) {
		List<FruitType> fruits = state(player).fruits();

		if (!fruits.isEmpty()) {
			int index = fruits.indexOf(state(player).fruit());
			select(player, fruits.get(Math.floorMod(index + step, fruits.size())));
		}
	}

	/** Lists the roster in chat. Clicking a name selects that power. */
	public static void showRoster(ServerPlayer player) {
		FruitState state = state(player);
		List<FruitType> fruits = state.fruits();

		if (fruits.isEmpty()) {
			player.sendSystemMessage(Component.translatable("message.randomfruits.roster_empty"));
			return;
		}

		MutableComponent list = Component.empty();

		for (FruitType type : fruits) {
			boolean selected = type == state.fruit();
			list.append(Component.literal(selected ? "[\u2714 " : "[").append(type.displayName()).append("] ")
					.withStyle(style -> style.withColor(type.color()).withBold(selected)
							.withClickEvent(new ClickEvent.RunCommand("/powers use " + type.id()))));
		}

		player.sendSystemMessage(Component.translatable("message.randomfruits.roster",
				fruits.size(), FruitType.values().length).withStyle(ChatFormatting.GOLD));
		player.sendSystemMessage(list);
	}

	/** Operator help for testing: every fruit at once. */
	public static void grantAll(ServerPlayer player) {
		cancelFlight(player);
		FruitState state = state(player);
		FruitType selected = state.fruit();

		for (FruitType type : FruitType.values()) {
			state = state.withFruit(type);
		}

		save(player, selected == null ? state : state.withFruit(selected));
	}

	public static void clear(ServerPlayer player) {
		cancelFlight(player);
		grounded(player);
		FruitAbilities.forget(player);
		save(player, FruitState.NONE);
	}

	/** Entry point for the network packet. Nothing sent by the client is trusted. */
	public static void useAbility(ServerPlayer player, int slot) {
		if (!player.isAlive() || player.isSpectator()) {
			return;
		}

		if (slot == AbilityPayload.SWITCH) {
			cycle(player, player.isShiftKeyDown() ? -1 : 1);
			return;
		}

		if (slot == AbilityPayload.LIST) {
			showRoster(player);
			return;
		}

		if (slot < 0 || slot >= FruitType.SLOT_COUNT) {
			return;
		}

		FruitState state = state(player);
		FruitType type = state.fruit();

		if (type == null || !type.hasAbility(slot)) {
			return;
		}

		long now = now(player);

		// The HUD already shows the remaining time, so a blocked press needs no message.
		if (state.remaining(type, slot, now) > 0L) {
			return;
		}

		if (type.ability(slot).action().test(player)) {
			// Read the state again: starting a flight has just changed it.
			save(player, state(player).withReadyAt(type, slot, now + type.cooldown(slot)));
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
			// A god keeps flying when a borrowed flight ends.
			if (!isGod(player)) {
				setFlightAllowed(player, false);
			}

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

			if (isGod(player) && !player.getAbilities().mayfly) {
				setFlightAllowed(player, true);
			}

			if (state.owns(FruitType.CLOCKWORK) && player.tickCount % 10 == 0) {
				FruitAbilities.remember(player);
			}

			if (player.tickCount % PASSIVE_INTERVAL == 0) {
				applyPassives(player);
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

			if (!isGod(player)) {
				player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100, 0, true, false, true));
			}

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

	/** Passive effects of the whole roster stay on. Where fruits share an effect, the strongest counts. */
	private static void applyPassives(ServerPlayer player) {
		Map<Holder<MobEffect>, Integer> strongest = new HashMap<>();

		for (FruitType type : state(player).fruits()) {
			boolean mortalGod = type == FruitType.GOD && !isGod(player);

			for (FruitType.Passive passive : type.passives()) {
				strongest.merge(passive.effect(), mortalGod ? 0 : passive.amplifier(), Math::max);
			}
		}

		strongest.forEach((effect, amplifier) ->
				player.addEffect(new MobEffectInstance(effect, PASSIVE_DURATION, amplifier, true, false, true)));
	}

	private static Component hud(FruitState state, FruitType type, long now) {
		MutableComponent line = Component.empty().append(type.displayName());
		List<FruitType> fruits = state.fruits();

		if (fruits.size() > 1) {
			line.append(Component.literal(" " + (fruits.indexOf(type) + 1) + "/" + fruits.size())
					.withStyle(ChatFormatting.GRAY));
		}

		for (int slot = 0; slot < FruitType.SLOT_COUNT; slot++) {
			if (!type.hasAbility(slot)) {
				continue;
			}

			long remaining = state.remaining(type, slot, now);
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
