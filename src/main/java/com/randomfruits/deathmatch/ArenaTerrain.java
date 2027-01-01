package com.randomfruits.deathmatch;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Picks an arena on dry land, far from spawn, and finds safe ground inside it. */
final class ArenaTerrain {
	private static final int MIN_DISTANCE = 3000;
	private static final int MAX_DISTANCE = 5000;
	private static final int FALLBACK_Y = 64;

	private ArenaTerrain() {
	}

	/** Tries one random spot. Returns null when it is ocean, void or otherwise unsuitable. */
	static DeathmatchData.@Nullable Arena tryPick(ServerLevel level, int arenaSize) {
		DeathmatchData.Arena spot = randomSpot(level, arenaSize);
		int step = arenaSize / 4;

		return isDry(level, spot.x(), spot.z())
				&& isDry(level, spot.x() + step, spot.z()) && isDry(level, spot.x() - step, spot.z())
				&& isDry(level, spot.x(), spot.z() + step) && isDry(level, spot.x(), spot.z() - step)
				? spot : null;
	}

	static DeathmatchData.Arena randomSpot(ServerLevel level, int arenaSize) {
		double angle = level.getRandom().nextDouble() * Math.PI * 2.0;
		double distance = MIN_DISTANCE + level.getRandom().nextDouble() * (MAX_DISTANCE - MIN_DISTANCE);

		// Stay inside the border the server owner already uses.
		double limit = level.getWorldBorder().getSize() / 2.0 - arenaSize;
		distance = Math.max(0.0, Math.min(distance, limit));

		return new DeathmatchData.Arena(
				(int) (level.getWorldBorder().getCenterX() + Math.cos(angle) * distance),
				(int) (level.getWorldBorder().getCenterZ() + Math.sin(angle) * distance), 0);
	}

	private static BlockPos surface(ServerLevel level, int x, int z) {
		// Heightmaps only exist for loaded chunks, so load it first.
		level.getChunk(x >> 4, z >> 4);
		return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
	}

	private static boolean isDry(ServerLevel level, int x, int z) {
		BlockPos top = surface(level, x, z);
		return top.getY() > level.getMinY() && isSolidGround(level.getBlockState(top.below()));
	}

	private static boolean isSolidGround(BlockState state) {
		return !state.isAir() && state.getFluidState().isEmpty();
	}

	/** A standing position at x/z. Over water, lava or void it lays a small glass platform. */
	static Vec3 standingSpot(ServerLevel level, double x, double z) {
		int blockX = (int) Math.floor(x);
		int blockZ = (int) Math.floor(z);
		BlockPos feet = surface(level, blockX, blockZ);

		if (feet.getY() <= level.getMinY()) {
			feet = new BlockPos(blockX, FALLBACK_Y, blockZ);
		}

		if (!isSolidGround(level.getBlockState(feet.below()))) {
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					level.setBlockAndUpdate(feet.offset(dx, -1, dz), Blocks.GLASS.defaultBlockState());
				}
			}
		}

		return new Vec3(blockX + 0.5, feet.getY(), blockZ + 0.5);
	}
}
