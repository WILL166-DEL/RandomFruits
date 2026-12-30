package com.randomfruits.client;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingContext;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import com.randomfruits.RandomFruitsMod;
import com.randomfruits.network.AbilityPayload;

/** Registers the ability and roster keys and reports presses to the server. */
public final class RandomFruitsClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		KeyMapping.Category category = KeyMapping.Category.register(RandomFruitsMod.id("abilities"));

		// The position in this array is the slot number sent to the server.
		KeyMapping[] keys = {
				key("ability_z", InputConstants.KEY_Z, category),
				key("ability_x", InputConstants.KEY_X, category),
				key("ability_c", InputConstants.KEY_C, category),
				key("switch_power", InputConstants.KEY_V, category),
				key("list_powers", InputConstants.KEY_K, category)
		};

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			for (int slot = 0; slot < keys.length; slot++) {
				boolean pressed = false;

				// Drain queued clicks so holding or mashing sends at most one packet per tick.
				while (keys[slot].consumeClick()) {
					pressed = true;
				}

				if (pressed && client.getConnection() != null && ClientPlayNetworking.canSend(AbilityPayload.TYPE)) {
					ClientPlayNetworking.send(new AbilityPayload(slot));
				}
			}
		});
	}

	private static KeyMapping key(String name, int code, KeyMapping.Category category) {
		return KeyMappingHelper.registerKeyMapping(
				new KeyMapping("key.randomfruits." + name, InputConstants.Type.KEYBOARD, code, category),
				KeyMappingContext.IN_GAME);
	}
}
