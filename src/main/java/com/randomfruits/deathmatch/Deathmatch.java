package com.randomfruits.deathmatch;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;

import com.randomfruits.arena.SkyArena;
import com.randomfruits.config.ModConfig;
import com.randomfruits.fruit.FruitManager;

/**
 * Timed last-player-standing match. After enough playtime everyone is moved to an
 * arena, the world border closes around it, and the last player alive wins.
 */
public final class Deathmatch {
	public enum Phase { WAITING, GRACE, SHRINKING, SUDDEN_DEATH, CELEBRATION }

	private static final int SECOND = 20;
	private static final int WARNING_SECONDS = 300;
	private static final int ARENA_ATTEMPTS = 12;
	private static final int CLOSED_SECONDS = 30;
	private static final int CELEBRATION_SECONDS = 10;
	private static final double SPAWN_RING = 0.35;
	private static final int BUILD_SECONDS = 180;
	private static final long BACKGROUND_BUILD_MS = 15L;
	private static final long URGENT_BUILD_MS = 35L;
	private static final float FALL_DAMAGE = 4.0F;

	private static Phase phase = Phase.WAITING;
	private static int phaseTicks;
	private static boolean solo;
	private static boolean timerDone;
	private static final Set<UUID> ALIVE = new LinkedHashSet<>();
	private static DeathmatchData.@Nullable Arena arena;
	private static @Nullable ServerBossEvent bar;

	/** The build or repair in progress, whether the arena is ready, and whether a match waits for it. */
	private static @Nullable SkyArena builder;
	private static boolean arenaReady;
	private static boolean startWhenBuilt;

	private Deathmatch() {
	}

	public static void register() {
		DeathmatchData.init();

		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			reset();
			timerDone = false;
			arenaReady = false;
			// A leftover backup means the server crashed during a match.
			restoreBorder(server);
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			if (isActive()) {
				finish(server);
			}

			reset();
		});
		ServerTickEvents.END_SERVER_TICK.register(Deathmatch::tick);

		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> {
			BlockPos center = level instanceof ServerLevel serverLevel && !player.isCreative() ? skyArenaCenter(serverLevel) : null;
			return center == null || !SkyArena.isProtected(center, pos);
		});
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
			BlockPos center = level instanceof ServerLevel serverLevel && !player.isCreative() ? skyArenaCenter(serverLevel) : null;

			if (center != null) {
				SkyArena.openCrate((ServerLevel) level, center, pos, state);
			}
		});

		ServerPlayerEvents.JOIN.register(Deathmatch::onArrive);
		ServerPlayerEvents.LEAVE.register(player -> {
			if (isContestant(player)) {
				eliminate(player, Component.translatable("deathmatch.randomfruits.left", player.getDisplayName()));
			}
		});
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
			if (!alive) {
				onArrive(newPlayer);
			}
		});

		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
				!(entity instanceof ServerPlayer player && isContestant(player)
						&& (phase == Phase.GRACE || phase == Phase.CELEBRATION)));

		// Losing players keep their items: the death is cancelled and they become spectators.
		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
			if (!(entity instanceof ServerPlayer player) || !isContestant(player) || holdsTotem(player)) {
				return true;
			}

			player.setHealth(player.getMaxHealth());
			eliminate(player, player.getCombatTracker().getDeathMessage());
			return false;
		});

		// Reached only if something bypassed a held totem.
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof ServerPlayer player && isContestant(player)) {
				eliminate(player, player.getCombatTracker().getDeathMessage());
			}
		});
	}

	// ---- Status ----

	public static Phase phase() {
		return phase;
	}

	public static boolean isActive() {
		return phase != Phase.WAITING;
	}

	public static int aliveCount() {
		return ALIVE.size();
	}

	public static boolean isContestant(ServerPlayer player) {
		return isActive() && ALIVE.contains(player.getUUID());
	}

	public static boolean isTimerOn() {
		return ModConfig.get().deathmatchEnabled && !timerDone;
	}

	public static long secondsUntilStart(MinecraftServer server) {
		long total = ModConfig.get().deathmatchMinutes * 60L;
		return Math.max(0L, total - DeathmatchData.world(server).playedTicks() / SECOND);
	}

	private static boolean holdsTotem(LivingEntity entity) {
		return entity.getItemInHand(InteractionHand.MAIN_HAND).is(Items.TOTEM_OF_UNDYING)
				|| entity.getItemInHand(InteractionHand.OFF_HAND).is(Items.TOTEM_OF_UNDYING);
	}

	// ---- Ticking ----

	private static void tick(MinecraftServer server) {
		phaseTicks++;
		tickBuilder(server);

		if (phaseTicks % SECOND != 0) {
			return;
		}

		int seconds = phaseTicks / SECOND;
		ModConfig config = ModConfig.get();

		switch (phase) {
			case WAITING -> tickWaiting(server);
			case GRACE -> {
				int left = config.arenaGraceSeconds - seconds;

				if (left <= 0) {
					startShrinking(server);
				} else {
					showBar(server, Component.translatable("deathmatch.randomfruits.bar.grace", left),
							(float) left / config.arenaGraceSeconds, BossEvent.BossBarColor.YELLOW);
				}
			}
			case SHRINKING -> {
				showMatchBar(server);

				if (seconds >= config.arenaShrinkSeconds + CLOSED_SECONDS) {
					enter(Phase.SUDDEN_DEATH);
					broadcast(server, Component.translatable("deathmatch.randomfruits.sudden_death")
							.withStyle(ChatFormatting.RED));
				}
			}
			case SUDDEN_DEATH -> {
				showMatchBar(server);

				// Hiding in the last few blocks cannot stall the match: damage grows every second.
				for (ServerPlayer player : contestants(server)) {
					if (isContestant(player) && phase == Phase.SUDDEN_DEATH) {
						player.hurtServer(player.level(), player.damageSources().magic(), 1.0F + seconds);
					}
				}
			}
			case CELEBRATION -> {
				if (seconds >= CELEBRATION_SECONDS) {
					finish(server);
				}
			}
		}

		if (phase == Phase.GRACE || phase == Phase.SHRINKING || phase == Phase.SUDDEN_DEATH) {
			bringBackEscapees(server);
		}
	}

	private static void tickBuilder(MinecraftServer server) {
		if (builder == null || !builder.work(startWhenBuilt ? URGENT_BUILD_MS : BACKGROUND_BUILD_MS)) {
			return;
		}

		builder = null;
		arenaReady = true;

		if (startWhenBuilt) {
			startWhenBuilt = false;
			launch(server);
		}
	}

	private static void tickWaiting(MinecraftServer server) {
		if (startWhenBuilt && builder != null) {
			showBar(server, Component.translatable("deathmatch.randomfruits.bar.building", (int) (builder.progress() * 100.0F)),
					builder.progress(), BossEvent.BossBarColor.BLUE);
			return;
		}

		ModConfig config = ModConfig.get();
		int online = server.getPlayerList().getPlayerCount();

		if (!isTimerOn() || online == 0) {
			hideBar();
			return;
		}

		long total = config.deathmatchMinutes * 60L * SECOND;
		long played = Math.min(total, DeathmatchData.world(server).playedTicks() + SECOND);
		DeathmatchData.setPlayedTicks(server, played);
		int left = (int) ((total - played) / SECOND);

		if (left > WARNING_SECONDS) {
			hideBar();

			if (left == 600) {
				announceCountdown(server, left);
			}

			return;
		}

		if (config.customArena) {
			// Raise or repair the arena in the background, so the match can begin on time.
			if (left <= BUILD_SECONDS) {
				beginBuilding(server);
			}
		} else if (DeathmatchData.world(server).arena().isEmpty()) {
			// Look for land one spot per second, to avoid a freeze at the start.
			DeathmatchData.Arena found = ArenaTerrain.tryPick(server.overworld(), config.arenaStartSize);

			if (found != null) {
				DeathmatchData.setArena(server, found);
			}
		}

		if (left > 0) {
			showBar(server, Component.translatable("deathmatch.randomfruits.bar.countdown", clock(left)),
					(float) left / WARNING_SECONDS, BossEvent.BossBarColor.PURPLE);

			if (left == 300 || left == 60 || left == 30 || left <= 10) {
				announceCountdown(server, left);
			}
		} else if (online >= 2) {
			start(server);
		} else {
			showBar(server, Component.translatable("deathmatch.randomfruits.bar.need_players"),
					1.0F, BossEvent.BossBarColor.PURPLE);
		}
	}

	// ---- Match flow ----

	/** Starts a match, building the arena first if needed. Returns false if one is running or nobody is online. */
	public static boolean start(MinecraftServer server) {
		if (isActive() || startWhenBuilt || server.getPlayerList().getPlayerCount() == 0) {
			return false;
		}

		if (ModConfig.get().customArena && !arenaReady) {
			beginBuilding(server);
			startWhenBuilt = true;
			broadcast(server, Component.translatable("deathmatch.randomfruits.building").withStyle(ChatFormatting.AQUA));
			return true;
		}

		return launch(server);
	}

	private static void beginBuilding(MinecraftServer server) {
		if (arenaReady || builder != null) {
			return;
		}

		ServerLevel level = server.overworld();
		DeathmatchData.Arena spot = DeathmatchData.world(server).arena()
				.orElseGet(() -> ArenaTerrain.randomSpot(level, SkyArena.BORDER_SIZE));

		if (spot.floor() == 0) {
			spot = new DeathmatchData.Arena(spot.x(), spot.z(), SkyArena.chooseFloor(level, spot.x(), spot.z()));
			DeathmatchData.setArena(server, spot);
		}

		builder = new SkyArena(level, spot.center());
	}

	/** Builds the whole arena at once and returns how many blocks are wrong afterwards. Used by the tests. */
	public static int buildNow(MinecraftServer server) {
		beginBuilding(server);

		if (builder == null) {
			return 0;
		}

		SkyArena finished = builder;
		finished.work(Long.MAX_VALUE / 2_000_000L);
		builder = null;
		arenaReady = true;
		return finished.countDifferences();
	}

	/** Center of the custom arena in this level, or null if there is none. */
	public static @Nullable BlockPos skyArenaCenter(ServerLevel level) {
		if (!ModConfig.get().customArena || level != level.getServer().overworld()) {
			return null;
		}

		DeathmatchData.Arena saved = DeathmatchData.world(level.getServer()).arena().orElse(null);
		return saved == null || saved.floor() == 0 ? null : saved.center();
	}

	private static int startSize() {
		return ModConfig.get().customArena ? SkyArena.BORDER_SIZE : ModConfig.get().arenaStartSize;
	}

	private static boolean launch(MinecraftServer server) {
		List<ServerPlayer> players = new ArrayList<>();

		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (player.isAlive()) {
				players.add(player);
			}
		}

		if (isActive() || players.isEmpty()) {
			return false;
		}

		ModConfig config = ModConfig.get();
		ServerLevel level = server.overworld();
		arena = findArena(server, level, startSize());
		BlockPos sky = skyArenaCenter(level);
		DeathmatchData.setPlayedTicks(server, 0L);
		solo = players.size() == 1;
		ALIVE.clear();

		for (int i = 0; i < players.size(); i++) {
			ServerPlayer player = players.get(i);
			double angle = Math.PI * 2.0 * i / players.size();
			double distance = startSize() * SPAWN_RING;
			Vec3 spot = sky != null ? SkyArena.spawnPoint(sky, angle) : ArenaTerrain.standingSpot(level,
					arena.x() + Math.cos(angle) * distance, arena.z() + Math.sin(angle) * distance);
			ALIVE.add(player.getUUID());
			rememberPosition(player);
			sendToArena(player, spot);
			player.setGameMode(GameType.SURVIVAL);
			refresh(player);
			title(player, Component.translatable("deathmatch.randomfruits.title").withStyle(ChatFormatting.RED),
					Component.translatable("deathmatch.randomfruits.subtitle"));
		}

		WorldBorder border = level.getWorldBorder();
		DeathmatchData.setBorderBackup(server, new WorldBorder.Settings(border));
		border.setCenter(arena.x() + 0.5, arena.z() + 0.5);
		border.setSize(startSize());
		border.setSafeZone(0.0);
		border.setDamagePerBlock(1.0);
		border.setWarningBlocks(8);

		enter(Phase.GRACE);
		broadcast(server, Component.translatable("deathmatch.randomfruits.started", config.arenaGraceSeconds)
				.withStyle(ChatFormatting.GOLD));
		return true;
	}

	private static void startShrinking(MinecraftServer server) {
		ModConfig config = ModConfig.get();
		ServerLevel level = server.overworld();
		level.getWorldBorder().lerpSizeBetween(startSize(), config.arenaEndSize,
				(long) config.arenaShrinkSeconds * SECOND, level.getGameTime());
		enter(Phase.SHRINKING);
		broadcast(server, Component.translatable("deathmatch.randomfruits.fight").withStyle(ChatFormatting.RED));
	}

	private static void eliminate(ServerPlayer player, Component reason) {
		// The winner cannot lose the match any more.
		if (phase == Phase.CELEBRATION || !ALIVE.remove(player.getUUID())) {
			return;
		}

		MinecraftServer server = player.level().getServer();

		if (player.isAlive()) {
			FruitManager.cancelFlight(player);
			player.setGameMode(GameType.SPECTATOR);
			title(player, Component.translatable("deathmatch.randomfruits.eliminated").withStyle(ChatFormatting.RED),
					Component.translatable("deathmatch.randomfruits.spectating"));
		}

		broadcast(server, Component.translatable("deathmatch.randomfruits.out", reason, ALIVE.size())
				.withStyle(ChatFormatting.GRAY));

		if (ALIVE.size() <= (solo ? 0 : 1)) {
			celebrate(server);
		}
	}

	private static void celebrate(MinecraftServer server) {
		ServerPlayer winner = ALIVE.isEmpty() ? null : server.getPlayerList().getPlayer(ALIVE.iterator().next());
		Component message = winner == null
				? Component.translatable("deathmatch.randomfruits.no_winner")
				: Component.translatable("deathmatch.randomfruits.winner", winner.getDisplayName());

		// Stop the border where it is so it cannot hurt the winner.
		WorldBorder border = server.overworld().getWorldBorder();
		border.setSize(border.getSize());
		enter(Phase.CELEBRATION);

		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			title(player, message.copy().withStyle(ChatFormatting.GOLD),
					Component.translatable("deathmatch.randomfruits.returning", CELEBRATION_SECONDS));
		}

		broadcast(server, message.copy().withStyle(ChatFormatting.GOLD));
		showBar(server, message, 1.0F, BossEvent.BossBarColor.GREEN);
	}

	/** Ends the match, puts the border back and sends everyone home. */
	private static void finish(MinecraftServer server) {
		restoreBorder(server);
		reset();
		// Repaired before the next match: crates refilled, damage undone, placed blocks removed.
		arenaReady = false;

		for (ServerPlayer player : List.copyOf(server.getPlayerList().getPlayers())) {
			if (player.isAlive()) {
				sendHome(player);
			}
		}

		timerDone = !ModConfig.get().deathmatchRepeats;
	}

	/** Operator stop. Returns false if no match is running. */
	public static boolean stop(MinecraftServer server) {
		if (startWhenBuilt) {
			startWhenBuilt = false;
			hideBar();
			broadcast(server, Component.translatable("deathmatch.randomfruits.stopped"));
			return true;
		}

		if (!isActive()) {
			return false;
		}

		broadcast(server, Component.translatable("deathmatch.randomfruits.stopped"));
		finish(server);
		return true;
	}

	public static void setArena(MinecraftServer server, int x, int z) {
		DeathmatchData.setArena(server, new DeathmatchData.Arena(x, z, 0));
		builder = null;
		arenaReady = false;
		startWhenBuilt = false;
	}

	// ---- Players ----

	/** Someone joined or respawned: spectators while a match runs, home otherwise. */
	private static void onArrive(ServerPlayer player) {
		if (isActive() && arena != null) {
			if (isContestant(player)) {
				return;
			}

			rememberPosition(player);
			sendToArena(player, middle(player.level().getServer()));
			player.setGameMode(GameType.SPECTATOR);
		} else {
			sendHome(player);
		}
	}

	private static void rememberPosition(ServerPlayer player) {
		// Keep an existing point: it holds the real home from before the match.
		if (DeathmatchData.returnPoint(player) == null) {
			DeathmatchData.setReturnPoint(player, DeathmatchData.ReturnPoint.of(player));
		}
	}

	private static Vec3 middle(MinecraftServer server) {
		BlockPos sky = skyArenaCenter(server.overworld());
		return sky != null ? SkyArena.centerPoint(sky) : ArenaTerrain.standingSpot(server.overworld(), arena.x(), arena.z());
	}

	private static void sendToArena(ServerPlayer player, Vec3 spot) {
		ServerLevel level = player.level().getServer().overworld();
		FruitManager.cancelFlight(player);
		FruitManager.grounded(player);
		player.removeAllEffects();
		player.closeContainer();
		player.stopRiding();
		player.teleportTo(level, spot.x, spot.y, spot.z, Set.of(), player.getYRot(), player.getXRot(), true);
		player.resetFallDistance();
	}

	private static void sendHome(ServerPlayer player) {
		DeathmatchData.ReturnPoint point = DeathmatchData.returnPoint(player);

		if (point == null) {
			return;
		}

		MinecraftServer server = player.level().getServer();
		ServerLevel level = server.getLevel(point.dimension());

		FruitManager.cancelFlight(player);
		player.stopRiding();
		player.teleportTo(level == null ? server.overworld() : level, point.x(), point.y(), point.z(),
				Set.of(), point.yaw(), point.pitch(), true);
		player.setGameMode(point.gameType());
		refresh(player);
		DeathmatchData.setReturnPoint(player, null);
	}

	private static void refresh(ServerPlayer player) {
		player.setHealth(player.getMaxHealth());
		player.clearFire();
		player.resetFallDistance();
	}

	/** Nobody leaves the match through a portal or by falling off the island. */
	private static void bringBackEscapees(MinecraftServer server) {
		BlockPos sky = skyArenaCenter(server.overworld());

		for (ServerPlayer player : contestants(server)) {
			if (arena == null || !player.isAlive()) {
				continue;
			}

			boolean fallen = sky != null && player.level() == server.overworld() && SkyArena.hasFallen(sky, player.getY());

			if (player.level() != server.overworld() || fallen) {
				// The middle is the one place that is always inside the border.
				sendToArena(player, middle(server));
			}

			if (fallen) {
				player.hurtServer(player.level(), player.damageSources().magic(), FALL_DAMAGE);
			}
		}
	}

	private static List<ServerPlayer> contestants(MinecraftServer server) {
		List<ServerPlayer> players = new ArrayList<>();

		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (isContestant(player)) {
				players.add(player);
			}
		}

		return players;
	}

	// ---- World ----

	private static DeathmatchData.Arena findArena(MinecraftServer server, ServerLevel level, int size) {
		DeathmatchData.Arena saved = DeathmatchData.world(server).arena().orElse(null);

		if (saved != null) {
			return saved;
		}

		DeathmatchData.Arena found = null;

		for (int i = 0; i < ARENA_ATTEMPTS && found == null; i++) {
			found = ArenaTerrain.tryPick(level, size);
		}

		if (found == null) {
			// Mostly ocean or void: players get glass platforms to start on.
			found = ArenaTerrain.randomSpot(level, size);
		}

		DeathmatchData.setArena(server, found);
		return found;
	}

	private static void restoreBorder(MinecraftServer server) {
		WorldBorder.Settings backup = DeathmatchData.borderBackup(server);

		if (backup == null) {
			return;
		}

		WorldBorder border = server.overworld().getWorldBorder();
		border.setCenter(backup.centerX(), backup.centerZ());
		border.setSize(backup.lerpTime() > 0L ? backup.lerpTarget() : backup.size());
		border.setSafeZone(backup.safeZone());
		border.setDamagePerBlock(backup.damagePerBlock());
		border.setWarningBlocks(backup.warningBlocks());
		border.setWarningTime(backup.warningTime());
		DeathmatchData.setBorderBackup(server, null);
	}

	private static void enter(Phase next) {
		phase = next;
		phaseTicks = 0;
	}

	private static void reset() {
		enter(Phase.WAITING);
		ALIVE.clear();
		arena = null;
		builder = null;
		startWhenBuilt = false;
		hideBar();
	}

	// ---- Messages ----

	private static void showMatchBar(MinecraftServer server) {
		double size = server.overworld().getWorldBorder().getSize();
		showBar(server, Component.translatable("deathmatch.randomfruits.bar.match", ALIVE.size(), (int) size),
				(float) (size / startSize()), BossEvent.BossBarColor.RED);
	}

	private static void showBar(MinecraftServer server, Component name, float progress, BossEvent.BossBarColor color) {
		if (bar == null) {
			bar = new ServerBossEvent(UUID.randomUUID(), name, color, BossEvent.BossBarOverlay.PROGRESS);
		}

		bar.setName(name);
		bar.setColor(color);
		bar.setProgress(Math.max(0.0F, Math.min(1.0F, progress)));

		// Rebuilt from the player list so respawned players do not leave stale entries.
		for (ServerPlayer shown : List.copyOf(bar.getPlayers())) {
			if (shown.isRemoved()) {
				bar.removePlayer(shown);
			}
		}

		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			bar.addPlayer(player);
		}
	}

	private static void hideBar() {
		if (bar != null) {
			bar.removeAllPlayers();
			bar = null;
		}
	}

	private static void announceCountdown(MinecraftServer server, int seconds) {
		broadcast(server, Component.translatable("deathmatch.randomfruits.countdown", clock(seconds))
				.withStyle(ChatFormatting.LIGHT_PURPLE));
	}

	private static void broadcast(MinecraftServer server, Component message) {
		server.getPlayerList().broadcastSystemMessage(message, false);
	}

	private static void title(ServerPlayer player, Component title, Component subtitle) {
		player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 60, 20));
		player.connection.send(new ClientboundSetSubtitleTextPacket(subtitle));
		player.connection.send(new ClientboundSetTitleTextPacket(title));
	}

	public static String clock(long seconds) {
		return String.format(java.util.Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
	}
}
