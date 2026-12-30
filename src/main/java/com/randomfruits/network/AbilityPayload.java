package com.randomfruits.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.randomfruits.RandomFruitsMod;

/** Client to server: a key was pressed. Slots 0 to 2 are the abilities on Z, X and C. */
public record AbilityPayload(int slot) implements CustomPacketPayload {
	public static final int SWITCH = 3;
	public static final int LIST = 4;

	public static final CustomPacketPayload.Type<AbilityPayload> TYPE =
			new CustomPacketPayload.Type<>(RandomFruitsMod.id("use_ability"));

	public static final StreamCodec<RegistryFriendlyByteBuf, AbilityPayload> CODEC =
			StreamCodec.composite(ByteBufCodecs.VAR_INT, AbilityPayload::slot, AbilityPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
