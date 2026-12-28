package com.randomfruits.drops;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.server.MinecraftServer;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

import com.randomfruits.RandomFruitsMod;
import com.randomfruits.config.ModConfig;

/** Per-world drop settings, saved with the world. The salt changes on every reshuffle. */
public record DropSettings(String modeId, long salt) {
	private static final Codec<DropSettings> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.STRING.fieldOf("mode").forGetter(DropSettings::modeId),
			Codec.LONG.optionalFieldOf("salt", 0L).forGetter(DropSettings::salt)
	).apply(instance, DropSettings::new));

	private static final AttachmentType<DropSettings> TYPE =
			AttachmentRegistry.createPersistent(RandomFruitsMod.id("drop_settings"), CODEC);

	/** Loads this class so the attachment type is registered during mod start-up. */
	public static void init() {
	}

	public DropMode mode() {
		return DropMode.byId(modeId);
	}

	public static DropSettings get(MinecraftServer server) {
		return server.globalAttachments().getAttachedOrElse(TYPE, new DropSettings(ModConfig.get().defaultMode, 0L));
	}

	public static void setMode(MinecraftServer server, DropMode mode) {
		server.globalAttachments().setAttached(TYPE, new DropSettings(mode.id(), get(server).salt()));
	}

	public static void reshuffle(MinecraftServer server) {
		DropSettings current = get(server);
		server.globalAttachments().setAttached(TYPE, new DropSettings(current.modeId(), current.salt() + 1L));
	}
}
