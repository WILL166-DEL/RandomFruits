package com.randomfruits.drops;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;

import com.randomfruits.fruit.FruitItem;

/**
 * Two halves. The loot event removes the vanilla drops; the break and death events
 * add the random one. Doing it in two steps means blocks that normally drop nothing
 * (glass, leaves, stone mined by hand) and mobs without loot still give an item.
 */
public final class RandomDropEvents {
	private RandomDropEvents() {
	}

	public static void register() {
		LootTableEvents.MODIFY_DROPS.register((table, context, drops) -> {
			ServerLevel level = context.getLevel();

			if (DropSettings.get(level.getServer()).mode() == DropMode.OFF) {
				return;
			}

			String path = table.unwrapKey().map(key -> key.identifier().getPath()).orElse("");
			Entity entity = context.getOptional(LootContextParams.THIS_ENTITY);

			if (path.startsWith("entities/") && entity instanceof Mob) {
				drops.clear();
			} else if (path.startsWith("blocks/")) {
				BlockState state = context.getOptional(LootContextParams.BLOCK_STATE);

				if (state == null) {
					return;
				}

				if (entity instanceof ServerPlayer) {
					drops.clear();
				} else if (!drops.isEmpty()) {
					// Explosions, broken supports and similar: swap the drop in place.
					drops.clear();
					ItemStack stack = RandomDropTable.roll(level, blockKey(state));

					if (!stack.isEmpty()) {
						drops.add(stack);
					}
				}
			}
		});

		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
			if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer
					&& !serverPlayer.isCreative()
					&& serverLevel.getGameRules().get(GameRules.BLOCK_DROPS)) {
				drop(serverLevel, blockKey(state), pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, serverPlayer);
			}
		});

		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof Mob && entity.level() instanceof ServerLevel level
					&& level.getGameRules().get(GameRules.MOB_DROPS)) {
				ServerPlayer killer = source.getEntity() instanceof ServerPlayer player ? player : null;
				String key = "entity/" + BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
				drop(level, key, entity.getX(), entity.getY() + 0.4, entity.getZ(), killer);
			}
		});
	}

	private static String blockKey(BlockState state) {
		return "block/" + BuiltInRegistries.BLOCK.getKey(state.getBlock());
	}

	private static void drop(ServerLevel level, String key, double x, double y, double z, @Nullable ServerPlayer player) {
		if (DropSettings.get(level.getServer()).mode() == DropMode.OFF) {
			return;
		}

		ItemStack stack = RandomDropTable.roll(level, key);

		if (stack.isEmpty()) {
			return;
		}

		ItemEntity item = new ItemEntity(level, x, y, z, stack);
		item.setDefaultPickUpDelay();

		if (stack.getItem() instanceof FruitItem fruit) {
			item.setGlowingTag(true);

			// Sent to chat because the cooldown HUD already uses the action bar.
			if (player != null) {
				player.sendSystemMessage(Component.translatable("message.randomfruits.pulled",
						fruit.fruitType().displayName()));
			}
		}

		level.addFreshEntity(item);
	}
}
