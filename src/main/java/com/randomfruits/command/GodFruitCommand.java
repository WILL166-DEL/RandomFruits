package com.randomfruits.command;

import com.mojang.brigadier.CommandDispatcher;

import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

import com.randomfruits.god.GodFruit;

/** /godfruit for everyone; /godfruit reveal and /godfruit hide for operators. */
public final class GodFruitCommand {
	private GodFruitCommand() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("godfruit")
				.executes(context -> {
					boolean found = GodFruit.isFound(context.getSource().getServer());
					context.getSource().sendSuccess(() -> Component.translatable(
							"commands.randomfruits.god." + (found ? "found" : "hidden")), false);
					return 1;
				})
				.then(Commands.literal("reveal")
						.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
						.executes(context -> {
							Component block = GodFruit.hidingPlace(context.getSource().getServer()).getName();
							context.getSource().sendSuccess(
									() -> Component.translatable("commands.randomfruits.god.reveal", block), false);
							return 1;
						}))
				.then(Commands.literal("hide")
						.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
						.executes(context -> {
							GodFruit.hide(context.getSource().getServer());
							context.getSource().sendSuccess(
									() -> Component.translatable("commands.randomfruits.god.hide"), true);
							return 1;
						})));
	}
}
