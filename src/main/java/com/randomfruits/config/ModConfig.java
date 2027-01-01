package com.randomfruits.config;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import net.fabricmc.loader.api.FabricLoader;

import com.randomfruits.RandomFruitsMod;

/** Settings read from config/randomfruits.json. Chances are 0.0 to 1.0 per drop. */
public final class ModConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static ModConfig instance = new ModConfig();

	/** Mode used by a world until someone runs /randomdrops mode. */
	public String defaultMode = "chaotic";

	public double fruitChance = 0.05;
	public double rareChance = 0.02;
	public double uncommonChance = 0.18;

	/** How often a tool, weapon or piece of armor arrives enchanted. */
	public double enchantedGearChance = 0.35;

	/** Relative weights of each fruit rarity, used once a fruit has been rolled. */
	public int uncommonFruitWeight = 50;
	public int rareFruitWeight = 30;
	public int legendaryFruitWeight = 14;
	public int mythicalFruitWeight = 6;

	/** Show the fruit name and cooldowns above the hotbar. */
	public boolean showCooldownHud = true;

	/** Move everyone to a shrinking arena after this many minutes of play. */
	public boolean deathmatchEnabled = true;
	public int deathmatchMinutes = 30;

	/** Restart the timer after each match. If false, only one timed match runs per server start. */
	public boolean deathmatchRepeats = true;

	/** Fight in the Sundered Crown, a custom arena built in the sky. If false, use natural land. */
	public boolean customArena = true;

	/** Arena width in blocks at the start (natural land only; the custom arena is always 150) and at the end, and how long the border takes to close. */
	public int arenaStartSize = 150;
	public int arenaEndSize = 6;
	public int arenaShrinkSeconds = 300;

	/** Seconds without damage after arriving, so everyone can load in and get ready. */
	public int arenaGraceSeconds = 15;

	/** Items that must never drop. Operator-only blocks are listed by default. */
	public List<String> excludedItems = new ArrayList<>(List.of(
			"minecraft:barrier",
			"minecraft:chain_command_block",
			"minecraft:command_block",
			"minecraft:command_block_minecart",
			"minecraft:debug_stick",
			"minecraft:jigsaw",
			"minecraft:knowledge_book",
			"minecraft:light",
			"minecraft:repeating_command_block",
			"minecraft:structure_block",
			"minecraft:structure_void",
			"minecraft:test_block",
			"minecraft:test_instance_block"
	));

	public static ModConfig get() {
		return instance;
	}

	public static void load() {
		Path file = FabricLoader.getInstance().getConfigDir().resolve("randomfruits.json");

		if (Files.exists(file)) {
			try (Reader reader = Files.newBufferedReader(file)) {
				ModConfig loaded = GSON.fromJson(reader, ModConfig.class);

				if (loaded != null) {
					loaded.sanitize();
					instance = loaded;
				}
			} catch (IOException | JsonParseException e) {
				// Leave the broken file alone so the owner can fix the typo.
				RandomFruitsMod.LOGGER.error("Could not read {}, using default settings", file, e);
				return;
			}
		}

		// Always written back, so settings added by an update appear in older files.
		try {
			Files.createDirectories(file.getParent());

			try (Writer writer = Files.newBufferedWriter(file)) {
				GSON.toJson(instance, writer);
			}
		} catch (IOException e) {
			RandomFruitsMod.LOGGER.error("Could not write {}", file, e);
		}
	}

	private void sanitize() {
		fruitChance = clampChance(fruitChance);
		rareChance = clampChance(rareChance);
		uncommonChance = clampChance(uncommonChance);
		enchantedGearChance = clampChance(enchantedGearChance);
		uncommonFruitWeight = clamp(uncommonFruitWeight, 0, 10000);
		rareFruitWeight = clamp(rareFruitWeight, 0, 10000);
		legendaryFruitWeight = clamp(legendaryFruitWeight, 0, 10000);
		mythicalFruitWeight = clamp(mythicalFruitWeight, 0, 10000);
		deathmatchMinutes = clamp(deathmatchMinutes, 1, 1440);
		arenaStartSize = clamp(arenaStartSize, 20, 1000);
		arenaEndSize = clamp(arenaEndSize, 2, arenaStartSize - 1);
		arenaShrinkSeconds = clamp(arenaShrinkSeconds, 10, 7200);
		arenaGraceSeconds = clamp(arenaGraceSeconds, 1, 300);

		if (defaultMode == null) {
			defaultMode = "chaotic";
		}

		if (excludedItems == null) {
			excludedItems = new ArrayList<>();
		}
	}

	private static int clamp(int value, int min, int max) {
		return Math.max(min, Math.min(max, value));
	}

	private static double clampChance(double value) {
		return Double.isNaN(value) ? 0.0 : Math.max(0.0, Math.min(1.0, value));
	}
}
