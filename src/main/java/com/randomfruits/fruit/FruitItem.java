package com.randomfruits.fruit;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** An edible item that adds a power to the eater's roster. */
public final class FruitItem extends Item {
	private final FruitType type;

	public FruitItem(FruitType type, Item.Properties properties) {
		super(properties);
		this.type = type;
	}

	public FruitType fruitType() {
		return type;
	}

	@Override
	public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
		if (entity instanceof ServerPlayer player && FruitManager.state(player).owns(type)) {
			// Nothing to gain, so do not waste the fruit: just select its power.
			FruitManager.select(player, type);
			player.containerMenu.sendAllDataToRemote();
			return stack;
		}

		ItemStack result = super.finishUsingItem(stack, level, entity);

		if (entity instanceof ServerPlayer player) {
			FruitManager.eat(player, type);
		}

		return result;
	}
}
