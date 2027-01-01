package com.randomfruits.test;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;

import com.randomfruits.arena.SkyArena;
import com.randomfruits.config.ModConfig;
import com.randomfruits.deathmatch.Deathmatch;
import com.randomfruits.drops.DropMode;
import com.randomfruits.drops.DropSettings;
import com.randomfruits.drops.RandomDropTable;
import com.randomfruits.fruit.FruitItems;
import com.randomfruits.fruit.FruitManager;
import com.randomfruits.fruit.FruitState;
import com.randomfruits.fruit.FruitType;
import com.randomfruits.god.GodFruit;
import com.randomfruits.network.AbilityPayload;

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

		// Every ability of every fruit must run without throwing. The tick loop then runs what they started.
		for (FruitType type : FruitType.values()) {
			FruitManager.eat(second, type);

			for (int slot = 0; slot < FruitType.SLOT_COUNT; slot++) {
				if (type.hasAbility(slot)) {
					// Called directly so cooldowns do not hide an ability from the test.
					type.ability(slot).action().test(second);
				}
			}
		}

		helper.assertTrue(FruitManager.isGod(second), "The last fruit eaten is not active");
		helper.assertFalse(allowsDamage(second), "A god was hurt");
		FruitManager.tick(server);
		helper.assertTrue(second.getAbilities().mayfly, "A god cannot fly");

		// Build first, so the match below starts at once. The timed match later uses the gradual build.
		long began = System.nanoTime();
		helper.assertValueEqual(Deathmatch.buildNow(server), 0, "wrong arena blocks");
		System.out.println("ARENA built in " + (System.nanoTime() - began) / 1_000_000L + " ms");
		BlockPos center = Deathmatch.skyArenaCenter(server.overworld());
		helper.assertTrue(center != null, "No arena center");
		checkArena(helper, server.overworld(), center);

		helper.assertTrue(Deathmatch.start(server), "Match did not start");
		helper.assertFalse(Deathmatch.start(server), "Second match started");
		helper.assertValueEqual(Deathmatch.aliveCount(), 3, "players alive");
		helper.assertTrue(border.getSize() == SkyArena.BORDER_SIZE, "Border was not set");
		helper.assertTrue(first.position().distanceTo(home) > 500.0, "Player was not moved");
		helper.assertTrue(border.isWithinBounds(first.position()), "Player is outside the arena");
		helper.assertFalse(FruitManager.isGod(second), "A god is immortal in a match");

		// 2 s grace, then halfway through the 20 s shrink.
		helper.runAfterDelay(245, () -> {
			double middle = (SkyArena.BORDER_SIZE + config.arenaEndSize) / 2.0;
			helper.assertTrue(Math.abs(border.getSize() - middle) < 10.0, "Border is " + border.getSize() + " halfway");
			helper.assertTrue(Deathmatch.phase() == Deathmatch.Phase.SHRINKING, "Wrong phase " + Deathmatch.phase());

			helper.assertTrue(allowsDamage(second), "A god cannot be hurt in a match");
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
			BlockPos floor = Deathmatch.skyArenaCenter(server.overworld()).offset(0, 0, 58);
			server.overworld().setBlockAndUpdate(floor, Blocks.AIR.defaultBlockState());
			server.overworld().setBlockAndUpdate(floor.above(), Blocks.DIRT.defaultBlockState());
		});

		helper.runAfterDelay(245 + 230 + 1000, () ->
				helper.assertFalse(Deathmatch.isActive(), "Timed match started too early"));

		helper.runAfterDelay(245 + 230 + 1240, () -> {
			helper.assertTrue(Deathmatch.isActive(), "Timer did not start a match");
			BlockPos floor = Deathmatch.skyArenaCenter(server.overworld()).offset(0, 0, 58);
			helper.assertTrue(!server.overworld().getBlockState(floor).isAir()
					&& server.overworld().getBlockState(floor.above()).isAir(), "Arena was not repaired");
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

	private static void checkArena(GameTestHelper helper, ServerLevel level, BlockPos center) {
		for (int degrees = 0; degrees < 360; degrees++) {
			BlockPos feet = BlockPos.containing(SkyArena.spawnPoint(center, Math.toRadians(degrees)));
			helper.assertTrue(level.getBlockState(feet).isAir() && level.getBlockState(feet.above()).isAir()
					&& !level.getBlockState(feet.below()).isAir(), "Bad arrival point at " + degrees);
		}

		BlockPos middle = BlockPos.containing(SkyArena.centerPoint(center));
		helper.assertTrue(level.getBlockState(middle).isAir() && !level.getBlockState(middle.below()).isAir(), "Bad center point");

		// The floor is protected; a crate is not, and gives items.
		helper.assertTrue(SkyArena.isProtected(center, middle.below()), "The dais can be broken");
		helper.assertFalse(SkyArena.isProtected(center, middle), "Placed blocks cannot be removed");
		BlockPos crate = null;

		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-20, 1, -20), center.offset(20, 20, 20))) {
			if (level.getBlockState(pos).is(Blocks.BARREL)) {
				crate = pos.immutable();
				break;
			}
		}

		helper.assertTrue(crate != null, "No crate near the center");
		helper.assertFalse(SkyArena.isProtected(center, crate), "A crate cannot be broken");
		int before = level.getEntitiesOfClass(ItemEntity.class, new AABB(crate).inflate(2.0)).size();
		SkyArena.openCrate(level, center, crate, level.getBlockState(crate));
		int after = level.getEntitiesOfClass(ItemEntity.class, new AABB(crate).inflate(2.0)).size();
		helper.assertTrue(after == before + 2, "A crate gave " + (after - before) + " bonus items");
	}

	@GameTest
	public void godFruitIsFoundOnce(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));

		GodFruit.hide(server);
		Block secret = GodFruit.hidingPlace(server);
		helper.assertTrue(secret != Blocks.AIR, "No hiding place");
		helper.assertFalse(GodFruit.onBreak(helper.getLevel(), player, pos, Blocks.DIRT), "Dirt held the fruit");
		helper.assertTrue(GodFruit.onBreak(helper.getLevel(), player, pos, secret), "Secret block was empty");
		helper.assertFalse(GodFruit.onBreak(helper.getLevel(), player, pos, secret), "Fruit found twice");
		helper.assertTrue(GodFruit.isFound(server), "Fruit is not marked as found");
		server.getPlayerList().remove(player);

		for (int i = 0; i < 20000; i++) {
			helper.assertFalse(RandomDropTable.roll(helper.getLevel(), "x").is(FruitItems.get(FruitType.GOD)), "God Fruit dropped at random");
		}

		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public void abilitiesHurtMobs(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		BlockPos spot = helper.absolutePos(new BlockPos(1, 2, 1));
		player.teleportTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
		FruitManager.eat(player, FruitType.STONE);
		Husk husk = helper.spawn(EntityTypes.HUSK, new BlockPos(2, 2, 1));
		float before = husk.getHealth();
		FruitManager.useAbility(player, 2);
		helper.assertTrue(husk.getHealth() < before, "Ground Breaker did no damage");
		helper.assertTrue(FruitManager.state(player).remaining(FruitType.STONE, 2, server(helper).overworld().getGameTime()) > 0L, "No cooldown was started");

		float after = husk.getHealth();
		FruitManager.useAbility(player, 2);
		helper.assertTrue(husk.getHealth() == after, "Ability ignored its cooldown");
		server(helper).getPlayerList().remove(player);
		helper.succeed();
	}

	@GameTest
	public void rosterKeepsEveryPower(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		helper.assertValueEqual(FruitType.values().length, 40, "number of fruits");
		helper.assertFalse(FruitManager.select(player, FruitType.FROST), "Selected a power that was never eaten");

		FruitManager.eat(player, FruitType.FROST);
		FruitManager.eat(player, FruitType.CALDERA);
		FruitManager.eat(player, FruitType.GALE);
		helper.assertValueEqual(FruitManager.state(player).fruits().size(), 3, "powers owned");
		helper.assertTrue(FruitManager.state(player).fruit() == FruitType.GALE, "Newest power is not selected");
		helper.assertTrue(player.hasEffect(MobEffects.FIRE_RESISTANCE), "An earlier passive was lost");

		// The switch key wraps around to the first power.
		FruitManager.useAbility(player, AbilityPayload.SWITCH);
		helper.assertTrue(FruitManager.state(player).fruit() == FruitType.FROST, "Switching did not wrap around");

		// Cooldowns belong to a fruit, so another power is ready while this one recharges.
		long now = server(helper).overworld().getGameTime();
		FruitManager.useAbility(player, 0);
		helper.assertTrue(FruitManager.state(player).remaining(FruitType.FROST, 0, now) > 0L, "No cooldown");
		helper.assertTrue(FruitManager.state(player).remaining(FruitType.CALDERA, 0, now) == 0L, "Cooldown is shared");

		// Eating a fruit twice selects it and gives the fruit back.
		ItemStack again = new ItemStack(FruitItems.get(FruitType.CALDERA));
		ItemStack left = again.finishUsingItem(helper.getLevel(), player);
		helper.assertValueEqual(left.getCount(), 1, "fruits left");
		helper.assertTrue(FruitManager.state(player).fruit() == FruitType.CALDERA, "Eating again did not select it");

		// The roster survives saving, and saves from before the roster keep their fruit.
		JsonElement saved = FruitState.CODEC.encodeStart(JsonOps.INSTANCE, FruitManager.state(player)).getOrThrow();
		helper.assertTrue(FruitState.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow().equals(FruitManager.state(player)), "Roster changed when saved");
		FruitState old = FruitState.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("{\"fruit\":\"dark\",\"z_ready_at\":5}")).getOrThrow();
		helper.assertTrue(old.owns(FruitType.DARK), "Old save lost its fruit");

		FruitManager.showRoster(player);
		FruitManager.clear(player);
		helper.assertTrue(FruitManager.state(player).fruits().isEmpty(), "Roster was not cleared");
		server(helper).getPlayerList().remove(player);
		helper.succeed();
	}

	private static MinecraftServer server(GameTestHelper helper) {
		return helper.getLevel().getServer();
	}

	private static boolean allowsDamage(ServerPlayer player) {
		return ServerLivingEntityEvents.ALLOW_DAMAGE.invoker().allowDamage(player, player.damageSources().magic(), 5.0F);
	}

	private static boolean die(ServerPlayer player) {
		return ServerLivingEntityEvents.ALLOW_DEATH.invoker().allowDeath(player, player.damageSources().magic(), 1000.0F);
	}
}
