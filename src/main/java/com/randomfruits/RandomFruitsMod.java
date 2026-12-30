package com.randomfruits;

import net.minecraft.resources.Identifier;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.randomfruits.ability.ActiveEffects;
import com.randomfruits.command.DeathmatchCommand;
import com.randomfruits.command.GodFruitCommand;
import com.randomfruits.command.PowersCommand;
import com.randomfruits.command.RandomDropsCommand;
import com.randomfruits.config.ModConfig;
import com.randomfruits.deathmatch.Deathmatch;
import com.randomfruits.drops.DropSettings;
import com.randomfruits.drops.RandomDropEvents;
import com.randomfruits.drops.RandomDropTable;
import com.randomfruits.fruit.FruitItems;
import com.randomfruits.fruit.FruitManager;
import com.randomfruits.god.GodFruit;
import com.randomfruits.network.AbilityPayload;

public final class RandomFruitsMod implements ModInitializer {
	public static final String MOD_ID = "randomfruits";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ModConfig.load();
		FruitItems.init();
		FruitManager.init();
		DropSettings.init();

		// Networking: the client only says "I pressed slot N". Everything else is decided here.
		PayloadTypeRegistry.serverboundPlay().register(AbilityPayload.TYPE, AbilityPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(AbilityPayload.TYPE,
				(payload, context) -> FruitManager.useAbility(context.player(), payload.slot()));

		CommandRegistrationCallback.EVENT.register(
				(dispatcher, buildContext, selection) -> {
					RandomDropsCommand.register(dispatcher);
					DeathmatchCommand.register(dispatcher);
					GodFruitCommand.register(dispatcher);
					PowersCommand.register(dispatcher);
				});

		RandomDropEvents.register();
		Deathmatch.register();
		GodFruit.register();

		ServerLifecycleEvents.SERVER_STARTED.register(RandomDropTable::rebuildPools);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> ActiveEffects.clearAll());

		ServerTickEvents.END_SERVER_TICK.register(server -> {
			FruitManager.tick(server);
			ActiveEffects.tickAll();
		});

		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
			if (!alive) {
				FruitManager.cancelFlight(newPlayer);
			}
		});

		LOGGER.info("Random Fruits loaded");
	}
}
