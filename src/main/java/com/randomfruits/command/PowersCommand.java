package com.randomfruits.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import com.randomfruits.fruit.FruitManager;
import com.randomfruits.fruit.FruitType;

/** /powers and /powers use for everyone; /powers all and /powers clear for operators. */
public final class PowersCommand {
	private PowersCommand() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		LiteralArgumentBuilder<CommandSourceStack> use = Commands.literal("use");

		for (FruitType type : FruitType.values()) {
			use.then(Commands.literal(type.id()).executes(context -> {
				ServerPlayer player = context.getSource().getPlayerOrException();

				if (!FruitManager.select(player, type)) {
					context.getSource().sendFailure(
							Component.translatable("commands.randomfruits.powers.not_owned", type.displayName()));
					return 0;
				}

				return 1;
			}));
		}

		dispatcher.register(Commands.literal("powers")
				.executes(context -> {
					FruitManager.showRoster(context.getSource().getPlayerOrException());
					return 1;
				})
				.then(use)
				.then(Commands.literal("all")
						.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
						.executes(context -> {
							FruitManager.grantAll(context.getSource().getPlayerOrException());
							context.getSource().sendSuccess(
									() -> Component.translatable("commands.randomfruits.powers.all"), true);
							return 1;
						}))
				.then(Commands.literal("clear")
						.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
						.executes(context -> {
							FruitManager.clear(context.getSource().getPlayerOrException());
							context.getSource().sendSuccess(
									() -> Component.translatable("commands.randomfruits.powers.clear"), true);
							return 1;
						})));
	}
}
