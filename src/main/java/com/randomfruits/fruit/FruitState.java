package com.randomfruits.fruit;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import org.jspecify.annotations.Nullable;

/**
 * Everything saved about a player's power. Times are world game times, so they
 * keep their meaning across logouts and server restarts. The record is immutable:
 * every change creates a new one and attaches it to the player.
 */
public record FruitState(String fruitId, long zReadyAt, long xReadyAt, long cReadyAt, long flightEndsAt) {
	public static final FruitState NONE = new FruitState("", 0L, 0L, 0L, 0L);

	public static final Codec<FruitState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.STRING.fieldOf("fruit").forGetter(FruitState::fruitId),
			Codec.LONG.optionalFieldOf("z_ready_at", 0L).forGetter(FruitState::zReadyAt),
			Codec.LONG.optionalFieldOf("x_ready_at", 0L).forGetter(FruitState::xReadyAt),
			Codec.LONG.optionalFieldOf("c_ready_at", 0L).forGetter(FruitState::cReadyAt),
			Codec.LONG.optionalFieldOf("flight_ends_at", 0L).forGetter(FruitState::flightEndsAt)
	).apply(instance, FruitState::new));

	public @Nullable FruitType fruit() {
		return FruitType.byId(fruitId);
	}

	/** Cooldowns are kept on purpose, so swapping fruits cannot be used to skip them. */
	public FruitState withFruit(FruitType type) {
		return new FruitState(type.id(), zReadyAt, xReadyAt, cReadyAt, 0L);
	}

	public FruitState withFlightEndsAt(long time) {
		return new FruitState(fruitId, zReadyAt, xReadyAt, cReadyAt, time);
	}

	public FruitState withReadyAt(int slot, long time) {
		return new FruitState(fruitId,
				slot == 0 ? time : zReadyAt,
				slot == 1 ? time : xReadyAt,
				slot == 2 ? time : cReadyAt,
				flightEndsAt);
	}

	/** Remaining ticks, capped so that rolling the world clock back can never lock an ability. */
	public long remaining(int slot, long now, int maxCooldown) {
		long readyAt = switch (slot) {
			case 0 -> zReadyAt;
			case 1 -> xReadyAt;
			default -> cReadyAt;
		};
		return Math.max(0L, Math.min(readyAt - now, maxCooldown));
	}
}
