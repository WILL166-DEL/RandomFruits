package com.randomfruits.command;

import com.mojang.brigadier.CommandDispatcher;

import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

import com.randomfruits.config.ModConfig;
import com.randomfruits.deathmatch.Deathmatch;

/** /deathmatch for everyone; /deathmatch start, stop and setarena for operators. */
public final class DeathmatchCommand {
	private DeathmatchCommand() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("deathmatch")
				.executes(context -> status(context.getSource()))
				.then(Commands.literal("start")
						.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
						.executes(context -> {
							if (!Deathmatch.start(context.getSource().getServer())) {
								context.getSource().sendFailure(Component.translatable("commands.randomfruits.deathmatch.cannot_start"));
								return 0;
							}

							return 1;
						}))
				.then(Commands.literal("stop")
						.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
						.executes(context -> {
							if (!Deathmatch.stop(context.getSource().getServer())) {
								context.getSource().sendFailure(Component.translatable("commands.randomfruits.deathmatch.not_running"));
								return 0;
							}

							return 1;
						}))
				.then(Commands.literal("setarena")
						.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
						.executes(context -> {
							CommandSourceStack source = context.getSource();

							if (source.getLevel() != source.getServer().overworld()) {
								source.sendFailure(Component.translatable("commands.randomfruits.deathmatch.overworld_only"));
								return 0;
							}

							int x = (int) Math.floor(source.getPosition().x);
							int z = (int) Math.floor(source.getPosition().z);
							Deathmatch.setArena(source.getServer(), x, z);
							source.sendSuccess(() -> Component.translatable("commands.randomfruits.deathmatch.arena_set", x, z), true);
							return 1;
						})));
	}

	private static int status(CommandSourceStack source) {
		Component message;

		if (Deathmatch.isActive()) {
			message = Component.translatable("commands.randomfruits.deathmatch.running", Deathmatch.aliveCount());
		} else if (!ModConfig.get().deathmatchEnabled) {
			message = Component.translatable("commands.randomfruits.deathmatch.disabled");
		} else {
			message = Component.translatable("commands.randomfruits.deathmatch.next",
					Deathmatch.clock(Deathmatch.secondsUntilStart(source.getServer())));
		}

		source.sendSuccess(() -> message, false);
		return 1;
	}
}
