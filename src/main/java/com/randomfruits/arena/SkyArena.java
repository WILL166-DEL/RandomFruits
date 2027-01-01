package com.randomfruits.arena;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import com.randomfruits.drops.RandomDropTable;

/**
 * Builds and repairs the custom arena in the world. Work is spread over many ticks so the
 * server never freezes. A repair compares every block with the design and replaces only what
 * differs, which also removes anything players placed.
 */
public final class SkyArena {
	/** Width of the world border that fits around the arena. */
	public static final int BORDER_SIZE = 150;

	private static final int MIN_CLEARANCE = 45;
	private static final int LOWEST_FLOOR = 170;
	private static final int CRATE_BONUS_ROLLS = 2;

	/** No neighbour updates, item drops or placement effects: lava and water must stay where they are put. */
	private static final int PLACE_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE
			| Block.UPDATE_SUPPRESS_DROPS | Block.UPDATE_SKIP_ON_PLACE;

	private static @Nullable ArenaDesign design;

	private final ServerLevel level;
	private final BlockPos center;
	private final int firstChunkX;
	private final int firstChunkZ;
	private final int chunksX;
	private final int chunksZ;
	private int column;

	/** The center is the middle of the arena floor. */
	public SkyArena(ServerLevel level, BlockPos center) {
		this.level = level;
		this.center = center;
		this.firstChunkX = center.getX() - ArenaDesign.RADIUS >> 4;
		this.firstChunkZ = center.getZ() - ArenaDesign.RADIUS >> 4;
		this.chunksX = (center.getX() + ArenaDesign.RADIUS >> 4) - firstChunkX + 1;
		this.chunksZ = (center.getZ() + ArenaDesign.RADIUS >> 4) - firstChunkZ + 1;
	}

	private static ArenaDesign design() {
		if (design == null) {
			design = new ArenaDesign();
		}

		return design;
	}

	// ---- Building ----

	/** Works for about the given time. Returns true once the whole arena matches the design. */
	public boolean work(long milliseconds) {
		long deadline = System.nanoTime() + milliseconds * 1_000_000L;

		while (column < columns()) {
			buildColumn(column++);

			if (System.nanoTime() >= deadline) {
				break;
			}
		}

		return column >= columns();
	}

	public float progress() {
		return (float) column / columns();
	}

	private int columns() {
		return chunksX * chunksZ * 256;
	}

	/** Columns are ordered chunk by chunk, so each chunk is loaded only once. */
	private void buildColumn(int index) {
		int chunk = index >> 8;
		int x = (firstChunkX + chunk % chunksX << 4) + (index & 15);
		int z = (firstChunkZ + chunk / chunksX << 4) + (index >> 4 & 15);
		int dx = x - center.getX();
		int dz = z - center.getZ();

		if (Math.abs(dx) > ArenaDesign.RADIUS || Math.abs(dz) > ArenaDesign.RADIUS) {
			return;
		}

		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

		for (int dy = ArenaDesign.MIN_Y; dy <= ArenaDesign.MAX_Y; dy++) {
			pos.set(x, center.getY() + dy, z);
			BlockState wanted = ArenaPalette.state(design().get(dx, dy, dz));

			if (level.getBlockState(pos) != wanted) {
				level.setBlock(pos, wanted, PLACE_FLAGS);
			}
		}
	}

	/** Counts blocks that differ from the design. Used by the tests. */
	public int countDifferences() {
		int different = 0;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

		for (int dx = -ArenaDesign.RADIUS; dx <= ArenaDesign.RADIUS; dx++) {
			for (int dz = -ArenaDesign.RADIUS; dz <= ArenaDesign.RADIUS; dz++) {
				for (int dy = ArenaDesign.MIN_Y; dy <= ArenaDesign.MAX_Y; dy++) {
					pos.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);

					if (level.getBlockState(pos) != ArenaPalette.state(design().get(dx, dy, dz))) {
						different++;
					}
				}
			}
		}

		return different;
	}

	// ---- Location ----

	/** A floor height well above the land below, and low enough for the spires to fit. */
	public static int chooseFloor(ServerLevel level, int x, int z) {
		int highest = level.getMinY();

		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				int sampleX = x + dx * 50;
				int sampleZ = z + dz * 50;
				level.getChunk(sampleX >> 4, sampleZ >> 4);
				highest = Math.max(highest, level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING,
						new BlockPos(sampleX, 0, sampleZ)).getY());
			}
		}

		return Math.min(Math.max(highest + MIN_CLEARANCE, LOWEST_FLOOR), level.getMaxY() - ArenaDesign.MAX_Y - 2);
	}

	/** An arrival point on the clear ring; the angle is in radians. */
	public static Vec3 spawnPoint(BlockPos center, double angle) {
		return new Vec3(center.getX() + Math.floor(Math.cos(angle) * ArenaDesign.SPAWN_RADIUS) + 0.5, center.getY() + 1.0,
				center.getZ() + Math.floor(Math.sin(angle) * ArenaDesign.SPAWN_RADIUS) + 0.5);
	}

	/** On top of the dais. */
	public static Vec3 centerPoint(BlockPos center) {
		return new Vec3(center.getX() + 0.5, center.getY() + 3.0, center.getZ() + 0.5);
	}

	public static boolean hasFallen(BlockPos center, double y) {
		return y < center.getY() - 6;
	}

	// ---- Rules ----

	private static Mat materialAt(BlockPos center, BlockPos pos) {
		return design().get(pos.getX() - center.getX(), pos.getY() - center.getY(), pos.getZ() - center.getZ());
	}

	/** True for everything that belongs to the arena except supply crates. */
	public static boolean isProtected(BlockPos center, BlockPos pos) {
		Mat mat = materialAt(center, pos);
		return mat != Mat.AIR && mat != Mat.CRATE;
	}

	/** Crates give extra random items, in every drop mode. */
	public static void openCrate(ServerLevel level, BlockPos center, BlockPos pos, BlockState broken) {
		if (materialAt(center, pos) != Mat.CRATE || !broken.is(Blocks.BARREL)) {
			return;
		}

		for (int i = 0; i < CRATE_BONUS_ROLLS; i++) {
			ItemStack stack = RandomDropTable.roll(level, "crate/" + pos.toShortString() + "/" + i);

			if (!stack.isEmpty()) {
				ItemEntity item = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack);
				item.setDefaultPickUpDelay();
				level.addFreshEntity(item);
			}
		}
	}
}
