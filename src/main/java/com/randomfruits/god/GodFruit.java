package com.randomfruits.god;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;

import com.randomfruits.RandomFruitsMod;
import com.randomfruits.fruit.FruitItems;
import com.randomfruits.fruit.FruitType;

/**
 * Each world secretly picks one kind of block. The first player to break one gets
 * the only God Fruit. The choice is random, so knowing the world seed does not help.
 */
public final class GodFruit {
	private record Hidden(String blockId, boolean found) {
		static final Codec<Hidden> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Codec.STRING.fieldOf("block").forGetter(Hidden::blockId),
				Codec.BOOL.fieldOf("found").forGetter(Hidden::found)
		).apply(instance, Hidden::new));
	}

	private static final AttachmentType<Hidden> HIDDEN =
			AttachmentRegistry.createPersistent(RandomFruitsMod.id("god_fruit"), Hidden.CODEC);

	/** Blocks that take some exploring to reach, but that every survival player can find and break. */
	private static final List<Block> HIDING_PLACES = List.of(
			Blocks.AMETHYST_BLOCK, Blocks.BASALT, Blocks.BLACKSTONE, Blocks.BLUE_ICE, Blocks.BONE_BLOCK,
			Blocks.BOOKSHELF, Blocks.CACTUS, Blocks.CALCITE, Blocks.CLAY, Blocks.COBWEB,
			Blocks.CRYING_OBSIDIAN, Blocks.DRIPSTONE_BLOCK, Blocks.EMERALD_ORE, Blocks.END_STONE, Blocks.GLOWSTONE,
			Blocks.HAY_BLOCK, Blocks.LAPIS_ORE, Blocks.MAGMA_BLOCK, Blocks.MELON, Blocks.MOSS_BLOCK,
			Blocks.MOSSY_COBBLESTONE, Blocks.MUD, Blocks.MYCELIUM, Blocks.NETHER_WART_BLOCK, Blocks.OBSIDIAN,
			Blocks.PACKED_ICE, Blocks.PODZOL, Blocks.PRISMARINE, Blocks.PUMPKIN, Blocks.RED_SAND,
			Blocks.SHROOMLIGHT, Blocks.SMOOTH_BASALT, Blocks.SOUL_SAND, Blocks.TERRACOTTA, Blocks.TUFF);

	private GodFruit() {
	}

	public static void register() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			if (!server.globalAttachments().hasAttached(HIDDEN)) {
				hide(server);
			}
		});

		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
			if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer
					&& !serverPlayer.isCreative()) {
				onBreak(serverLevel, serverPlayer, pos, state.getBlock());
			}
		});
	}

	/** Hides the fruit in a new random block, also after it has been found. */
	public static void hide(MinecraftServer server) {
		Block block = HIDING_PLACES.get(server.overworld().getRandom().nextInt(HIDING_PLACES.size()));
		server.globalAttachments().setAttached(HIDDEN, new Hidden(BuiltInRegistries.BLOCK.getKey(block).toString(), false));
	}

	public static boolean isFound(MinecraftServer server) {
		Hidden hidden = server.globalAttachments().getAttached(HIDDEN);
		return hidden != null && hidden.found();
	}

	/** The secret block. */
	public static Block hidingPlace(MinecraftServer server) {
		Hidden hidden = server.globalAttachments().getAttached(HIDDEN);

		for (Block block : HIDING_PLACES) {
			if (hidden != null && BuiltInRegistries.BLOCK.getKey(block).toString().equals(hidden.blockId())) {
				return block;
			}
		}

		return Blocks.AIR;
	}

	/** Returns true if this block held the fruit. */
	public static boolean onBreak(ServerLevel level, ServerPlayer player, BlockPos pos, Block block) {
		MinecraftServer server = level.getServer();

		if (isFound(server) || block != hidingPlace(server)) {
			return false;
		}

		server.globalAttachments().setAttached(HIDDEN, new Hidden(BuiltInRegistries.BLOCK.getKey(block).toString(), true));

		ItemEntity item = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
				new ItemStack(FruitItems.get(FruitType.GOD)));
		item.setDefaultPickUpDelay();
		item.setGlowingTag(true);
		item.setUnlimitedLifetime();
		level.addFreshEntity(item);
		level.playSound(null, pos.getX(), pos.getY(), pos.getZ(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0F, 0.5F);

		server.getPlayerList().broadcastSystemMessage(Component.translatable("message.randomfruits.god_found",
				player.getDisplayName(), block.getName()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
		return true;
	}
}
