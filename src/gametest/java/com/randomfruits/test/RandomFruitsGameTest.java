package com.randomfruits.test;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;

import com.randomfruits.config.ModConfig;
import com.randomfruits.deathmatch.Deathmatch;
import com.randomfruits.drops.DropMode;
import com.randomfruits.drops.DropSettings;
import com.randomfruits.drops.RandomDropTable;
import com.randomfruits.fruit.FruitManager;
import com.randomfruits.fruit.FruitType;

public class RandomFruitsGameTest {
	@GameTest
	public void dropsRollAndShuffleIsStable(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();

		for (int i = 0; i < 3000; i++) {
			helper.assertFalse(RandomDropTable.roll(helper.getLevel(), "block/test:" + i).isEmpty(), "Empty chaotic drop");
		}

		DropSettings.setMode(server, DropMode.SHUFFLED);

		for (int i = 0; i < 500; i++) {
			ItemStack first = RandomDropTable.roll(helper.getLevel(), "block/test:" + i);
			ItemStack second = RandomDropTable.roll(helper.getLevel(), "block/test:" + i);
			helper.assertTrue(ItemStack.matches(first, second), "Shuffled drop changed for " + i);
		}

		DropSettings.setMode(server, DropMode.CHAOTIC);
		helper.succeed();
	}

	/** One test, because abilities and the match both act on every player on the server. */
	@GameTest(maxTicks = 2400)
	public void deathmatchRunsFromStartToFinish(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		WorldBorder border = server.overworld().getWorldBorder();
		double originalSize = border.getSize();
		double originalCenter = border.getCenterX();

		ModConfig config = ModConfig.get();
		config.arenaGraceSeconds = 2;
		config.arenaShrinkSeconds = 20;

		ServerPlayer first = helper.makeMockServerPlayerInLevel();
		ServerPlayer second = helper.makeMockServerPlayerInLevel();
		ServerPlayer third = helper.makeMockServerPlayerInLevel();
		first.setGameMode(GameType.SURVIVAL);
		Vec3 home = first.position();

		// Every ability of every fruit must run without throwing.
		for (FruitType type : FruitType.values()) {
			FruitManager.eat(second, type);

			for (int slot = 0; slot < FruitType.SLOT_COUNT; slot++) {
				FruitManager.useAbility(second, slot);
			}
		}

		helper.assertTrue(FruitManager.state(second).fruit() == FruitType.LIGHT, "Fruit was not replaced");

		helper.assertTrue(Deathmatch.start(server), "Match did not start");
		helper.assertFalse(Deathmatch.start(server), "Second match started");
		helper.assertValueEqual(Deathmatch.aliveCount(), 3, "players alive");
		helper.assertTrue(border.getSize() == config.arenaStartSize, "Border was not set");
		helper.assertTrue(first.position().distanceTo(home) > 500.0, "Player was not moved");
		helper.assertTrue(border.isWithinBounds(first.position()), "Player is outside the arena");

		// 2 s grace, then halfway through the 20 s shrink.
		helper.runAfterDelay(245, () -> {
			double middle = (config.arenaStartSize + config.arenaEndSize) / 2.0;
			helper.assertTrue(Math.abs(border.getSize() - middle) < 10.0, "Border is " + border.getSize() + " halfway");
			helper.assertTrue(Deathmatch.phase() == Deathmatch.Phase.SHRINKING, "Wrong phase " + Deathmatch.phase());

			helper.assertFalse(die(first), "Death was not cancelled");
			helper.assertTrue(first.gameMode.getGameModeForPlayer() == GameType.SPECTATOR, "Loser is not spectating");
			helper.assertTrue(first.getHealth() > 0.0F, "Loser has no health");
			helper.assertValueEqual(Deathmatch.aliveCount(), 2, "players alive");

			die(second);
			helper.assertTrue(Deathmatch.phase() == Deathmatch.Phase.CELEBRATION, "No winner declared");
			helper.assertTrue(Deathmatch.isContestant(third), "Wrong winner");
		});

		helper.runAfterDelay(245 + 230, () -> {
			helper.assertFalse(Deathmatch.isActive(), "Match did not end");
			helper.assertTrue(border.getSize() == originalSize && border.getCenterX() == originalCenter, "Border not restored");
			helper.assertTrue(first.position().distanceTo(home) < 3.0, "Player was not returned");
			helper.assertTrue(first.gameMode.getGameModeForPlayer() == GameType.SURVIVAL, "Game mode not restored");

			// From here on nobody starts a match: the playtime timer has to do it.
			config.deathmatchMinutes = 1;
		});

		helper.runAfterDelay(245 + 230 + 1000, () ->
				helper.assertFalse(Deathmatch.isActive(), "Timed match started too early"));

		helper.runAfterDelay(245 + 230 + 1240, () -> {
			helper.assertTrue(Deathmatch.isActive(), "Timer did not start a match");
			helper.assertValueEqual(Deathmatch.aliveCount(), 3, "players alive");
			helper.assertTrue(Deathmatch.stop(server), "Match did not stop");
			helper.assertTrue(border.getSize() == originalSize, "Border not restored after stop");
			helper.assertTrue(first.position().distanceTo(home) < 3.0, "Player was not returned after stop");

			for (ServerPlayer player : new ServerPlayer[] {first, second, third}) {
				server.getPlayerList().remove(player);
			}

			helper.succeed();
		});
	}

	private static boolean die(ServerPlayer player) {
		return ServerLivingEntityEvents.ALLOW_DEATH.invoker().allowDeath(player, player.damageSources().magic(), 1000.0F);
	}
}
