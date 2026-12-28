package com.randomfruits.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

import com.randomfruits.drops.DropMode;
import com.randomfruits.drops.DropSettings;

/** /randomdrops, /randomdrops mode &lt;shuffled|chaotic|off&gt;, /randomdrops reshuffle */
public final class RandomDropsCommand {
	private RandomDropsCommand() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		LiteralArgumentBuilder<CommandSourceStack> mode = Commands.literal("mode");

		for (DropMode value : DropMode.values()) {
			mode.then(Commands.literal(value.id()).executes(context -> {
				DropSettings.setMode(context.getSource().getServer(), value);
				context.getSource().sendSuccess(
						() -> Component.translatable("commands.randomfruits.mode.set", value.id()), true);
				return 1;
			}));
		}

		dispatcher.register(Commands.literal("randomdrops")
				.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
				.executes(context -> {
					String current = DropSettings.get(context.getSource().getServer()).mode().id();
					context.getSource().sendSuccess(
							() -> Component.translatable("commands.randomfruits.mode.query", current), false);
					return 1;
				})
				.then(mode)
				.then(Commands.literal("reshuffle").executes(context -> {
					DropSettings.reshuffle(context.getSource().getServer());
					context.getSource().sendSuccess(
							() -> Component.translatable("commands.randomfruits.reshuffled"), true);
					return 1;
				})));
	}
}
