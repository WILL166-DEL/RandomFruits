package com.randomfruits.deathmatch;

import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.border.WorldBorder;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

import com.randomfruits.RandomFruitsMod;

/** Everything about deathmatches that must survive a restart or crash. */
final class DeathmatchData {
	/** Playtime since the last match, and the arena center once one has been picked. */
	record World(long playedTicks, Optional<Arena> arena) {
		static final World EMPTY = new World(0L, Optional.empty());

		static final Codec<World> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Codec.LONG.fieldOf("played_ticks").forGetter(World::playedTicks),
				Arena.CODEC.optionalFieldOf("arena").forGetter(World::arena)
		).apply(instance, World::new));
	}

	/** Floor is the height of the custom arena, or 0 while it has not been built. */
	record Arena(int x, int z, int floor) {
		static final Codec<Arena> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Codec.INT.fieldOf("x").forGetter(Arena::x),
				Codec.INT.fieldOf("z").forGetter(Arena::z),
				Codec.INT.optionalFieldOf("floor", 0).forGetter(Arena::floor)
		).apply(instance, Arena::new));

		BlockPos center() {
			return new BlockPos(x, floor, z);
		}
	}

	/** Where a player was, and in which game mode, before being taken to the arena. */
	record ReturnPoint(ResourceKey<Level> dimension, double x, double y, double z,
			float yaw, float pitch, GameType gameType) {
		static final Codec<ReturnPoint> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				ResourceKey.codec(Registries.DIMENSION).fieldOf("dimension").forGetter(ReturnPoint::dimension),
				Codec.DOUBLE.fieldOf("x").forGetter(ReturnPoint::x),
				Codec.DOUBLE.fieldOf("y").forGetter(ReturnPoint::y),
				Codec.DOUBLE.fieldOf("z").forGetter(ReturnPoint::z),
				Codec.FLOAT.fieldOf("yaw").forGetter(ReturnPoint::yaw),
				Codec.FLOAT.fieldOf("pitch").forGetter(ReturnPoint::pitch),
				GameType.CODEC.fieldOf("game_type").forGetter(ReturnPoint::gameType)
		).apply(instance, ReturnPoint::new));

		static ReturnPoint of(ServerPlayer player) {
			return new ReturnPoint(player.level().dimension(), player.getX(), player.getY(), player.getZ(),
					player.getYRot(), player.getXRot(), player.gameMode.getGameModeForPlayer());
		}
	}

	private static final AttachmentType<World> WORLD =
			AttachmentRegistry.createPersistent(RandomFruitsMod.id("deathmatch"), World.CODEC);

	/** Present only while a match has replaced the normal world border. */
	private static final AttachmentType<WorldBorder.Settings> BORDER_BACKUP =
			AttachmentRegistry.createPersistent(RandomFruitsMod.id("border_backup"), WorldBorder.Settings.CODEC);

	private static final AttachmentType<ReturnPoint> RETURN_POINT = AttachmentRegistry.create(
			RandomFruitsMod.id("return_point"),
			builder -> builder.persistent(ReturnPoint.CODEC).copyOnDeath());

	private DeathmatchData() {
	}

	/** Loads this class so the attachment types are registered during mod start-up. */
	static void init() {
	}

	static World world(MinecraftServer server) {
		return server.globalAttachments().getAttachedOrElse(WORLD, World.EMPTY);
	}

	static void setPlayedTicks(MinecraftServer server, long ticks) {
		server.globalAttachments().setAttached(WORLD, new World(ticks, world(server).arena()));
	}

	static void setArena(MinecraftServer server, Arena arena) {
		server.globalAttachments().setAttached(WORLD, new World(world(server).playedTicks(), Optional.of(arena)));
	}

	static WorldBorder.@Nullable Settings borderBackup(MinecraftServer server) {
		return server.globalAttachments().getAttached(BORDER_BACKUP);
	}

	static void setBorderBackup(MinecraftServer server, WorldBorder.@Nullable Settings settings) {
		server.globalAttachments().setAttached(BORDER_BACKUP, settings);
	}

	static @Nullable ReturnPoint returnPoint(ServerPlayer player) {
		return player.getAttached(RETURN_POINT);
	}

	static void setReturnPoint(ServerPlayer player, @Nullable ReturnPoint point) {
		player.setAttached(RETURN_POINT, point);
	}
}
