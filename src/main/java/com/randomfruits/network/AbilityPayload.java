package com.randomfruits.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.randomfruits.RandomFruitsMod;

/** Client to server: ability key pressed. Slot 0 = Z, 1 = X, 2 = C. */
public record AbilityPayload(int slot) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<AbilityPayload> TYPE =
			new CustomPacketPayload.Type<>(RandomFruitsMod.id("use_ability"));

	public static final StreamCodec<RegistryFriendlyByteBuf, AbilityPayload> CODEC =
			StreamCodec.composite(ByteBufCodecs.VAR_INT, AbilityPayload::slot, AbilityPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
