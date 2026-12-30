package com.randomfruits.fruit;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import org.jspecify.annotations.Nullable;

/**
 * Everything saved about a player's powers: the roster of fruits they have eaten,
 * which one is selected, and the cooldowns of each. Times are world game times, so
 * they keep their meaning across logouts and restarts. The record is immutable:
 * every change creates a new one and attaches it to the player.
 */
public record FruitState(String fruitId, List<String> roster, Map<String, Long> readyAt, long flightEndsAt) {
	public static final FruitState NONE = new FruitState("", List.of(), Map.of(), 0L);

	public static final Codec<FruitState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.STRING.fieldOf("fruit").forGetter(FruitState::fruitId),
			Codec.STRING.listOf().optionalFieldOf("roster", List.of()).forGetter(FruitState::roster),
			Codec.unboundedMap(Codec.STRING, Codec.LONG).optionalFieldOf("ready_at", Map.of()).forGetter(FruitState::readyAt),
			Codec.LONG.optionalFieldOf("flight_ends_at", 0L).forGetter(FruitState::flightEndsAt)
	).apply(instance, FruitState::new));

	public FruitState {
		// Saves from before the roster existed only name one fruit: keep it.
		if (roster.isEmpty() && !fruitId.isEmpty()) {
			roster = List.of(fruitId);
		}

		roster = List.copyOf(roster);
		readyAt = Map.copyOf(readyAt);
	}

	/** The selected fruit, whose abilities are on the keys. */
	public @Nullable FruitType fruit() {
		return FruitType.byId(fruitId);
	}

	/** Every fruit the player has eaten, in the order they were eaten. */
	public List<FruitType> fruits() {
		List<FruitType> fruits = new ArrayList<>();

		for (String id : roster) {
			FruitType type = FruitType.byId(id);

			if (type != null) {
				fruits.add(type);
			}
		}

		return fruits;
	}

	public boolean owns(FruitType type) {
		return roster.contains(type.id());
	}

	/** Selects a fruit, adding it to the roster if it is new. */
	public FruitState withFruit(FruitType type) {
		List<String> all = new ArrayList<>(roster);

		if (!all.contains(type.id())) {
			all.add(type.id());
		}

		return new FruitState(type.id(), all, readyAt, 0L);
	}

	public FruitState withFlightEndsAt(long time) {
		return new FruitState(fruitId, roster, readyAt, time);
	}

	public FruitState withReadyAt(FruitType type, int slot, long time) {
		Map<String, Long> all = new HashMap<>(readyAt);
		all.put(key(type, slot), time);
		return new FruitState(fruitId, roster, all, flightEndsAt);
	}

	/** Remaining ticks, capped so that rolling the world clock back can never lock an ability. */
	public long remaining(FruitType type, int slot, long now) {
		long ready = readyAt.getOrDefault(key(type, slot), 0L);
		return Math.max(0L, Math.min(ready - now, type.cooldown(slot)));
	}

	private static String key(FruitType type, int slot) {
		return type.id() + "." + slot;
	}
}
