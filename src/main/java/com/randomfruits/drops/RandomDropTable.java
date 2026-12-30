package com.randomfruits.drops;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;

import com.randomfruits.RandomFruitsMod;
import com.randomfruits.config.ModConfig;
import com.randomfruits.fruit.FruitItem;
import com.randomfruits.fruit.FruitItems;
import com.randomfruits.fruit.FruitTier;
import com.randomfruits.fruit.FruitType;

/** Sorts the whole item registry into rarity pools and rolls drops from them. */
public final class RandomDropTable {
	/** Powerful items whose own rarity is too low to place them in the rare pool. */
	private static final Set<String> ALWAYS_RARE = Set.of(
			"ancient_debris", "beacon", "conduit", "dragon_egg", "dragon_head", "elytra",
			"enchanted_golden_apple", "end_crystal", "heart_of_the_sea", "heavy_core", "mace",
			"nether_star", "shulker_shell", "totem_of_undying", "trident",
			"ender_dragon_spawn_egg", "wither_spawn_egg", "warden_spawn_egg");

	private static List<Item> common = List.of();
	private static List<Item> uncommon = List.of();
	private static List<Item> rare = List.of();

	private RandomDropTable() {
	}

	public static void rebuildPools(MinecraftServer server) {
		Set<String> excluded = new HashSet<>(ModConfig.get().excludedItems);
		List<Item> commonPool = new ArrayList<>();
		List<Item> uncommonPool = new ArrayList<>();
		List<Item> rarePool = new ArrayList<>();

		for (Item item : BuiltInRegistries.ITEM) {
			Identifier id = BuiltInRegistries.ITEM.getKey(item);

			// Fruits have their own configurable roll. Disabled experimental items are skipped.
			if (item == Items.AIR || item instanceof FruitItem || excluded.contains(id.toString())
					|| !item.isEnabled(server.overworld().enabledFeatures())) {
				continue;
			}

			switch (tierOf(item, id.getPath())) {
				case 2 -> rarePool.add(item);
				case 1 -> uncommonPool.add(item);
				default -> commonPool.add(item);
			}
		}

		common = List.copyOf(commonPool);
		uncommon = List.copyOf(uncommonPool);
		rare = List.copyOf(rarePool);
		RandomFruitsMod.LOGGER.info("Random drop pools: {} common, {} uncommon, {} rare",
				common.size(), uncommon.size(), rare.size());
	}

	private static int tierOf(Item item, String path) {
		Rarity rarity = item.getDefaultInstance().getRarity();

		if (ALWAYS_RARE.contains(path) || path.startsWith("netherite_")
				|| rarity == Rarity.RARE || rarity == Rarity.EPIC) {
			return 2;
		}

		if (rarity == Rarity.UNCOMMON || path.contains("diamond") || path.contains("emerald")
				|| path.endsWith("_spawn_egg") || path.endsWith("shulker_box")) {
			return 1;
		}

		return 0;
	}

	/** Rolls a drop for a source such as "block/minecraft:stone" using the world's current mode. */
	public static ItemStack roll(ServerLevel level, String sourceKey) {
		DropSettings settings = DropSettings.get(level.getServer());

		if (settings.mode() == DropMode.SHUFFLED) {
			long seed = level.getServer().overworld().getSeed();
			return roll(level, RandomSource.create(hash(seed, settings.salt(), sourceKey)));
		}

		return roll(level, level.getRandom());
	}

	private static ItemStack roll(ServerLevel level, RandomSource random) {
		ModConfig config = ModConfig.get();

		if (random.nextDouble() < config.fruitChance) {
			FruitType fruit = rollFruit(config, random);

			if (fruit != null) {
				return new ItemStack(FruitItems.get(fruit));
			}
		}

		double tier = random.nextDouble();
		List<Item> pool = common;

		if (tier < config.rareChance) {
			pool = rare;
		} else if (tier < config.rareChance + config.uncommonChance) {
			pool = uncommon;
		}

		if (pool.isEmpty()) {
			pool = common;
		}

		if (pool.isEmpty()) {
			return ItemStack.EMPTY;
		}

		return finish(level, new ItemStack(pool.get(random.nextInt(pool.size()))), random);
	}

	/** Picks a rarity first, then any fruit of that rarity. The God Fruit has no weight, so it never appears. */
	private static FruitType rollFruit(ModConfig config, RandomSource random) {
		int[] weights = {config.uncommonFruitWeight, config.rareFruitWeight,
				config.legendaryFruitWeight, config.mythicalFruitWeight};
		int total = 0;

		for (int weight : weights) {
			total += weight;
		}

		if (total <= 0) {
			return null;
		}

		int pick = random.nextInt(total);
		int tier = 0;

		while (pick >= weights[tier]) {
			pick -= weights[tier++];
		}

		List<FruitType> options = new ArrayList<>();

		for (FruitType type : FruitType.values()) {
			if (type.tier() == FruitTier.values()[tier]) {
				options.add(type);
			}
		}

		return options.get(random.nextInt(options.size()));
	}

	/** Fills in items that would otherwise be blank: potions, enchanted books and gear. */
	private static ItemStack finish(ServerLevel level, ItemStack stack, RandomSource random) {
		if (stack.is(Items.POTION) || stack.is(Items.SPLASH_POTION)
				|| stack.is(Items.LINGERING_POTION) || stack.is(Items.TIPPED_ARROW)) {
			List<Holder<Potion>> potions = new ArrayList<>();
			BuiltInRegistries.POTION.listElements().forEach(potions::add);
			Holder<Potion> potion = potions.get(random.nextInt(potions.size()));
			stack.set(DataComponents.POTION_CONTENTS,
					new PotionContents(Optional.of(potion), Optional.empty(), List.of(), Optional.empty()));
			return stack;
		}

		if (stack.is(Items.ENCHANTED_BOOK)) {
			List<Holder<Enchantment>> all = allEnchantments(level);

			if (all.isEmpty()) {
				return stack;
			}

			Holder<Enchantment> enchantment = all.get(random.nextInt(all.size()));
			int maxLevel = enchantment.value().getMaxLevel();
			return EnchantmentHelper.createBook(new EnchantmentInstance(enchantment, 1 + random.nextInt(maxLevel)));
		}

		if (stack.isDamageableItem() && random.nextDouble() < ModConfig.get().enchantedGearChance) {
			enchantGear(level, stack, random);
		}

		return stack;
	}

	private static void enchantGear(ServerLevel level, ItemStack stack, RandomSource random) {
		List<Holder<Enchantment>> options = new ArrayList<>();

		for (Holder<Enchantment> enchantment : allEnchantments(level)) {
			if (enchantment.value().canEnchant(stack)) {
				options.add(enchantment);
			}
		}

		List<Holder<Enchantment>> chosen = new ArrayList<>();
		int wanted = 1 + random.nextInt(3);

		while (chosen.size() < wanted && !options.isEmpty()) {
			Holder<Enchantment> next = options.remove(random.nextInt(options.size()));

			if (EnchantmentHelper.isEnchantmentCompatible(chosen, next)) {
				stack.enchant(next, 1 + random.nextInt(next.value().getMaxLevel()));
				chosen.add(next);
			}
		}
	}

	private static List<Holder<Enchantment>> allEnchantments(ServerLevel level) {
		List<Holder<Enchantment>> list = new ArrayList<>();
		level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).listElements().forEach(list::add);
		return list;
	}

	/** Mixes seed, salt and source name so similar names still give unrelated results. */
	private static long hash(long seed, long salt, String key) {
		long value = seed ^ (salt * 0x9E3779B97F4A7C15L) ^ 0xCBF29CE484222325L;

		for (int i = 0; i < key.length(); i++) {
			value = (value ^ key.charAt(i)) * 0x100000001B3L;
		}

		value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
		value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
		return value ^ (value >>> 31);
	}
}
