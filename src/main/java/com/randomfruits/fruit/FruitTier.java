package com.randomfruits.fruit;

import net.minecraft.world.item.Rarity;

/** How rare a fruit is. The tag is used in tooltips and translations. */
public enum FruitTier {
	UNCOMMON("uncommon", Rarity.UNCOMMON),
	RARE("rare", Rarity.RARE),
	LEGENDARY("legendary", Rarity.RARE),
	MYTHICAL("mythical", Rarity.EPIC),
	DIVINE("divine", Rarity.EPIC);

	private final String tag;
	private final Rarity rarity;

	FruitTier(String tag, Rarity rarity) {
		this.tag = tag;
		this.rarity = rarity;
	}

	public String tag() {
		return tag;
	}

	public Rarity rarity() {
		return rarity;
	}
}
