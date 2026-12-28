package com.randomfruits.fruit;

import org.jspecify.annotations.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Rarity;

/** The available fruits. Cooldowns are in ticks (20 per second); 0 means the slot has no ability. */
public enum FruitType {
	FLAME("flame", Rarity.UNCOMMON, "uncommon", ChatFormatting.GOLD, 40, 400, 120),
	DARK("dark", Rarity.EPIC, "mythical", ChatFormatting.DARK_PURPLE, 240, 60, 160),
	LIGHT("light", Rarity.RARE, "legendary", ChatFormatting.YELLOW, 50, 200, 0);

	public static final int SLOT_COUNT = 3;
	public static final String[] KEY_NAMES = {"Z", "X", "C"};

	private final String id;
	private final Rarity rarity;
	private final String rarityTag;
	private final ChatFormatting color;
	private final int[] cooldowns;

	FruitType(String id, Rarity rarity, String rarityTag, ChatFormatting color, int z, int x, int c) {
		this.id = id;
		this.rarity = rarity;
		this.rarityTag = rarityTag;
		this.color = color;
		this.cooldowns = new int[] {z, x, c};
	}

	public String id() {
		return id;
	}

	public Rarity rarity() {
		return rarity;
	}

	public String rarityTag() {
		return rarityTag;
	}

	public ChatFormatting color() {
		return color;
	}

	public int cooldown(int slot) {
		return cooldowns[slot];
	}

	public boolean hasAbility(int slot) {
		return cooldowns[slot] > 0;
	}

	public Component displayName() {
		return Component.translatable("item.randomfruits." + id + "_fruit").withStyle(color);
	}

	public Component abilityName(int slot) {
		return Component.translatable("ability.randomfruits." + id + "." + KEY_NAMES[slot].toLowerCase(java.util.Locale.ROOT));
	}

	public static @Nullable FruitType byId(String id) {
		for (FruitType type : values()) {
			if (type.id.equals(id)) {
				return type;
			}
		}

		return null;
	}
}
