package com.randomfruits.fruit;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemLore;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;

import com.randomfruits.RandomFruitsMod;

public final class FruitItems {
	private static final Map<FruitType, FruitItem> ITEMS = new EnumMap<>(FruitType.class);

	private FruitItems() {
	}

	public static void init() {
		for (FruitType type : FruitType.values()) {
			ITEMS.put(type, register(type));
		}

		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FOOD_AND_DRINKS).register(output -> {
			for (FruitItem item : ITEMS.values()) {
				output.accept(item);
			}
		});
	}

	public static FruitItem get(FruitType type) {
		return ITEMS.get(type);
	}

	private static FruitItem register(FruitType type) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, RandomFruitsMod.id(type.id() + "_fruit"));

		Item.Properties properties = new Item.Properties()
				.setId(key)
				.stacksTo(1)
				.fireResistant()
				.rarity(type.tier().rarity())
				.food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.6F).alwaysEdible().build())
				.component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)
				.component(DataComponents.LORE, new ItemLore(tooltip(type)));

		return Registry.register(BuiltInRegistries.ITEM, key, new FruitItem(type, properties));
	}

	private static List<Component> tooltip(FruitType type) {
		List<Component> lines = new ArrayList<>();
		lines.add(Component.translatable("tooltip.randomfruits.rarity." + type.tier().tag())
				.withStyle(style -> style.withColor(type.color()).withBold(true).withItalic(false)));
		lines.add(Component.translatable("tooltip.randomfruits." + type.id() + ".passive")
				.withStyle(style -> style.withColor(ChatFormatting.GREEN).withItalic(false)));

		for (int slot = 0; slot < FruitType.SLOT_COUNT; slot++) {
			if (type.hasAbility(slot)) {
				lines.add(Component.literal("[" + FruitType.KEY_NAMES[slot] + "] ")
						.append(type.abilityName(slot))
						.withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false)));
			}
		}

		lines.add(Component.translatable("tooltip.randomfruits.replace")
				.withStyle(style -> style.withColor(ChatFormatting.DARK_GRAY).withItalic(true)));
		return lines;
	}
}
