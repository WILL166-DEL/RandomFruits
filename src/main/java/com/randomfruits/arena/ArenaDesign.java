package com.randomfruits.arena;

import static com.randomfruits.arena.Mat.*;

/**
 * The Sundered Crown: a ruined colosseum on a floating island, split into four elemental
 * quarters around a raised dais. This class only decides which material goes where and has
 * no Minecraft code, so the result is the same every time.
 *
 * <p>Coordinates are relative to the center. Y 0 is the floor, so players stand at Y 1.
 * North is -Z. Quarters: frost north-west, void north-east, verdant south-west, ember south-east.
 */
final class ArenaDesign {
	static final int RADIUS = 74;
	static final int MIN_Y = -34;
	static final int MAX_Y = 54;
	/** A clear ring between the walkway and the stands, where players arrive. */
	static final int SPAWN_RADIUS = 58;

	private static final int SIZE = RADIUS * 2 + 1;
	private static final int HEIGHT = MAX_Y - MIN_Y + 1;
	private static final Mat[] MATERIALS = Mat.values();

	private static final int DAIS = 11;
	private static final int MOAT_INNER = 14;
	private static final int MOAT_OUTER = 18;
	private static final int ROAD = 3;
	private static final int WALK_INNER = 50;
	private static final int WALK_OUTER = 53;
	private static final int WALK_Y = 9;
	private static final int STANDS = 63;
	private static final int WALL = 70;
	private static final int WALL_TOP = 19;

	private enum Quarter { FROST, VOID, VERDANT, EMBER }

	private final byte[] blocks = new byte[SIZE * SIZE * HEIGHT];

	ArenaDesign() {
		island();
		floor();
		dais();
		ember(24, 24);
		frost(-24, -24);
		verdant(-24, 24);
		voidQuarter(26, -26);
		walkway();
		stands();
		gates();
		spires();
		crown();
		crates();
		driftingRocks();
	}

	// ---- Access ----

	Mat get(int x, int y, int z) {
		return inside(x, y, z) ? MATERIALS[blocks[index(x, y, z)]] : AIR;
	}

	private static boolean inside(int x, int y, int z) {
		return Math.abs(x) <= RADIUS && Math.abs(z) <= RADIUS && y >= MIN_Y && y <= MAX_Y;
	}

	private static int index(int x, int y, int z) {
		return ((y - MIN_Y) * SIZE + z + RADIUS) * SIZE + x + RADIUS;
	}

	private void put(int x, int y, int z, Mat mat) {
		if (inside(x, y, z)) {
			blocks[index(x, y, z)] = (byte) mat.ordinal();
		}
	}

	private void putIfAir(int x, int y, int z, Mat mat) {
		if (get(x, y, z) == AIR) {
			put(x, y, z, mat);
		}
	}

	private void column(int x, int from, int to, int z, Mat mat) {
		for (int y = from; y <= to; y++) {
			put(x, y, z, mat);
		}
	}

	// ---- Shapes ----

	private interface Painter {
		Mat at(int x, int y, int z);
	}

	private void ball(double cx, double cy, double cz, double rx, double ry, double rz, Painter painter) {
		for (int x = (int) Math.floor(cx - rx); x <= Math.ceil(cx + rx); x++) {
			for (int y = (int) Math.floor(cy - ry); y <= Math.ceil(cy + ry); y++) {
				for (int z = (int) Math.floor(cz - rz); z <= Math.ceil(cz + rz); z++) {
					double dx = (x - cx) / rx;
					double dy = (y - cy) / ry;
					double dz = (z - cz) / rz;

					if (dx * dx + dy * dy + dz * dz <= 1.0) {
						Mat mat = painter.at(x, y, z);

						if (mat != null) {
							put(x, y, z, mat);
						}
					}
				}
			}
		}
	}

	/** A tapering spike from one point to another. */
	private void spike(double x0, double y0, double z0, double x1, double y1, double z1, double thick, double thin, Painter painter) {
		double length = Math.sqrt((x1 - x0) * (x1 - x0) + (y1 - y0) * (y1 - y0) + (z1 - z0) * (z1 - z0));
		int steps = (int) (length * 2.0) + 1;

		for (int i = 0; i <= steps; i++) {
			double t = (double) i / steps;
			double radius = Math.max(0.6, thick + (thin - thick) * t);
			ball(x0 + (x1 - x0) * t, y0 + (y1 - y0) * t, z0 + (z1 - z0) * t, radius, radius, radius, painter);
		}
	}

	// ---- Noise: repeatable, so the arena can be rebuilt block for block ----

	private static double hash(int x, int y, int z) {
		long h = x * 0x9E3779B97F4A7C15L ^ y * 0xC2B2AE3D27D4EB4FL ^ z * 0x165667B19E3779F9L;
		h = (h ^ (h >>> 29)) * 0xBF58476D1CE4E5B9L;
		h ^= h >>> 32;
		return (h & 0xFFFFFF) / (double) 0x1000000;
	}

	private static double noise(double x, double z, int seed) {
		int ix = (int) Math.floor(x);
		int iz = (int) Math.floor(z);
		double fx = smooth(x - ix);
		double fz = smooth(z - iz);
		double top = hash(ix, seed, iz) * (1.0 - fx) + hash(ix + 1, seed, iz) * fx;
		double bottom = hash(ix, seed, iz + 1) * (1.0 - fx) + hash(ix + 1, seed, iz + 1) * fx;
		return top * (1.0 - fz) + bottom * fz;
	}

	private static double smooth(double t) {
		return t * t * (3.0 - 2.0 * t);
	}

	private static double radius(int x, int z) {
		return Math.sqrt(x * x + z * z);
	}

	private static Quarter quarter(int x, int z) {
		if (z < 0) {
			return x < 0 ? Quarter.FROST : Quarter.VOID;
		}

		return x < 0 ? Quarter.VERDANT : Quarter.EMBER;
	}

	private static boolean onRoad(int x, int z) {
		return Math.min(Math.abs(x), Math.abs(z)) <= ROAD;
	}

	private static Mat light(Quarter quarter) {
		return switch (quarter) {
			case EMBER -> SHROOMLIGHT;
			case FROST -> SEA_LANTERN;
			case VERDANT -> VERDANT_LIGHT;
			case VOID -> PEARL_LIGHT;
		};
	}

	private static Mat glass(Quarter quarter) {
		return switch (quarter) {
			case EMBER -> GLASS_ORANGE;
			case FROST -> GLASS_CYAN;
			case VERDANT -> GLASS_LIME;
			case VOID -> GLASS_PURPLE;
		};
	}

	private static Mat banner(Quarter quarter) {
		return switch (quarter) {
			case EMBER -> CONCRETE_RED;
			case FROST -> CONCRETE_CYAN;
			case VERDANT -> CONCRETE_LIME;
			case VOID -> CONCRETE_PURPLE;
		};
	}

	/** Weathered masonry that takes on the character of its quarter. */
	private static Mat masonry(int x, int y, int z) {
		double h = hash(x, y, z);

		return switch (quarter(x, z)) {
			case EMBER -> h < 0.18 ? BLACK_BRICKS_CRACKED : h < 0.75 ? BLACK_BRICKS : h < 0.9 ? DEEP_BRICKS : GILDED;
			case FROST -> h < 0.55 ? CALCITE_BRICKS : h < 0.85 ? ICE_BRICKS : DEEP_BRICKS;
			case VERDANT -> h < 0.6 ? MOSSY_BRICKS : h < 0.8 ? DEEP_BRICKS : h < 0.92 ? DEEP_BRICKS_CRACKED : MOSS;
			case VOID -> h < 0.5 ? END_BRICKS : h < 0.8 ? PURPUR : h < 0.93 ? DEEP_BRICKS : OBSIDIAN;
		};
	}

	// ---- The floating island ----

	private void island() {
		for (int x = -RADIUS; x <= RADIUS; x++) {
			for (int z = -RADIUS; z <= RADIUS; z++) {
				double r = radius(x, z);

				if (r > 73.5) {
					continue;
				}

				double edge = 1.0 - Math.pow(r / 74.0, 2.2);
				double depth = 4.0 + edge * 15.0 + noise(x / 9.0, z / 9.0, 1) * 6.0 * Math.min(1.0, edge * 3.0 + 0.3);

				// Hanging stone teeth.
				double tooth = noise(x / 4.0, z / 4.0, 2);

				if (tooth > 0.68) {
					depth += (tooth - 0.68) * 34.0 * (0.4 + edge);
				}

				int bottom = Math.max(MIN_Y, (int) -depth);

				for (int y = bottom; y <= 0; y++) {
					double vein = noise(x / 5.0 + y / 6.0, z / 5.0 - y / 7.0, 3);
					Mat mat = vein > 0.8 ? AMETHYST : hash(x, y / 2, z) < 0.3 ? TUFF : DEEPSLATE;

					if (y == bottom && vein > 0.72 && vein <= 0.8) {
						mat = CRYING_OBSIDIAN;
					}

					put(x, y, z, mat);
				}

				if (hash(x, 77, z) < 0.006 && r < 68.0) {
					int length = 3 + (int) (hash(x, 78, z) * 5.0);

					for (int i = 1; i < length; i++) {
						put(x, bottom - i, z, CHAIN);
					}

					put(x, bottom - length, z, SOUL_LANTERN_HANGING);
				}
			}
		}
	}

	// ---- Floor and roads ----

	private void floor() {
		for (int x = -RADIUS; x <= RADIUS; x++) {
			for (int z = -RADIUS; z <= RADIUS; z++) {
				double r = radius(x, z);

				if (r > 73.5) {
					continue;
				}

				int across = Math.min(Math.abs(x), Math.abs(z));
				int along = Math.max(Math.abs(x), Math.abs(z));
				Mat mat;

				if (r < STANDS && across <= ROAD) {
					mat = across == ROAD ? DEEP_CHISELED
							: across == 0 && along % 6 == 0 ? light(quarter(x == 0 ? z : x, z == 0 ? -x : z))
							: across == 0 ? GOLD : hash(x, 5, z) < 0.15 ? DEEP_TILES_CRACKED : DEEP_TILES;
				} else if (r >= WALK_OUTER + 1.5) {
					mat = promenade(x, z, r);
				} else {
					mat = quarterFloor(x, z);
				}

				put(x, 0, z, mat);
			}
		}

		// Low walls and lamps along the roads, open every few blocks so nobody is boxed in.
		for (int along = MOAT_OUTER + 3; along < WALK_INNER - 2; along++) {
			for (int side = -1; side <= 1; side += 2) {
				for (int end = -1; end <= 1; end += 2) {
					int edge = side * (ROAD + 1);
					boolean lamp = along % 9 == 3;

					if (lamp) {
						lampPost(edge, end * along);
						lampPost(end * along, edge);
					} else if (along % 9 == 2 || along % 9 == 4) {
						put(edge, 1, end * along, DEEP_WALL);
						put(end * along, 1, edge, DEEP_WALL);
					}
				}
			}
		}
	}

	private void lampPost(int x, int z) {
		put(x, 1, z, DEEP_CHISELED);
		column(x, 2, 4, z, DEEP_WALL);
		put(x, 5, z, light(quarter(x, z)));
		put(x, 6, z, DEEP_WALL);
	}

	private static Mat promenade(int x, int z, double r) {
		double angle = Math.toDegrees(Math.atan2(z, x)) + 360.0;

		if (Math.abs(r - SPAWN_RADIUS) < 0.6) {
			return angle % 15.0 < 1.2 ? light(quarter(x, z)) : BLACK_POLISHED;
		}

		if (Math.abs(r - 55.5) < 0.6 || Math.abs(r - 61.0) < 0.6) {
			return QUARTZ;
		}

		return hash(x, 6, z) < 0.12 ? DEEP_TILES_CRACKED : DEEP_TILES;
	}

	private static Mat quarterFloor(int x, int z) {
		double n = noise(x / 6.0, z / 6.0, 11);
		double h = hash(x, 7, z);

		// Lights set into the ground keep the arena bright enough that monsters do not spawn.
		if (Math.floorMod(x, 7) == 3 && Math.floorMod(z, 7) == 3) {
			return light(quarter(x, z));
		}

		return switch (quarter(x, z)) {
			case EMBER -> n > 0.72 ? MAGMA : h < 0.3 ? SMOOTH_BASALT : h < 0.85 ? BLACKSTONE : GILDED;
			case FROST -> n > 0.62 ? PACKED_ICE : n < 0.25 ? CALCITE : h < 0.06 ? BLUE_ICE : SNOW;
			case VERDANT -> n > 0.7 ? MUD : h < 0.08 ? ROOTS : h < 0.16 ? MOSSY_BRICKS : MOSS;
			case VOID -> n > 0.66 ? OBSIDIAN : n < 0.25 ? PURPUR : h < 0.06 ? CRYING_OBSIDIAN : END_STONE;
		};
	}

	// ---- The center ----

	private void dais() {
		for (int x = -MOAT_OUTER - 1; x <= MOAT_OUTER + 1; x++) {
			for (int z = -MOAT_OUTER - 1; z <= MOAT_OUTER + 1; z++) {
				double r = radius(x, z);

				if (r <= DAIS + 0.3) {
					column(x, 1, 2, z, DEEP_BRICKS);
					put(x, 2, z, star(x, z, r));
				} else if (r <= DAIS + 1.4) {
					put(x, 1, z, DEEP_BRICKS);
					put(x, 2, z, stairInward(x, z));
				} else if (r <= DAIS + 2.5) {
					put(x, 1, z, stairInward(x, z));
				} else if (r >= MOAT_INNER + 0.3 && r <= MOAT_OUTER && !onRoad(x, z)) {
					moat(x, z);
				} else if (r > DAIS + 2.5 && r <= MOAT_OUTER + 1.2 && !onRoad(x, z)) {
					put(x, 0, z, QUARTZ);
				}
			}
		}

		// An iron base under a beacon sends a beam of light up through the crown.
		for (int x = -1; x <= 1; x++) {
			for (int z = -1; z <= 1; z++) {
				put(x, 0, z, IRON);
			}
		}

		put(0, 1, 0, BEACON);
		put(0, 2, 0, CLEAR_GLASS);
	}

	/** A black and white eight-pointed star inside a gold ring. */
	private static Mat star(int x, int z, double r) {
		if (Math.abs(r - 9.7) < 0.55) {
			return GOLD;
		}

		if (r > 9.7) {
			return DEEP_CHISELED;
		}

		if (Math.abs(x) == 7 && z == 0 || Math.abs(z) == 7 && x == 0 || Math.abs(x) == 5 && Math.abs(z) == 5) {
			return SEA_LANTERN;
		}

		double angle = Math.atan2(z, x);
		double points = 4.0 + 4.6 * Math.pow(Math.abs(Math.cos(2.0 * angle)), 2.5) + 2.2 * Math.pow(Math.abs(Math.sin(2.0 * angle)), 6.0);
		return r < 2.3 ? GOLD : r < points ? QUARTZ : BLACK_POLISHED;
	}

	private static Mat stairInward(int x, int z) {
		if (Math.abs(x) > Math.abs(z)) {
			return x > 0 ? STAIR_WEST : STAIR_EAST;
		}

		return z > 0 ? STAIR_NORTH : STAIR_SOUTH;
	}

	private void moat(int x, int z) {
		put(x, -2, z, DEEP_BRICKS);

		switch (quarter(x, z)) {
			case EMBER -> {
				put(x, -1, z, MAGMA);
				put(x, 0, z, LAVA);
			}
			case FROST -> {
				put(x, -1, z, SEA_LANTERN);
				put(x, 0, z, hash(x, 9, z) < 0.3 ? BLUE_ICE : GLASS_CYAN);
			}
			case VERDANT -> {
				put(x, -1, z, hash(x, 9, z) < 0.15 ? VERDANT_LIGHT : MOSS);
				put(x, 0, z, WATER);
			}
			case VOID -> {
				put(x, -1, z, hash(x, 9, z) < 0.5 ? PEARL_LIGHT : CRYING_OBSIDIAN);
				put(x, 0, z, GLASS_PURPLE);
			}
		}
	}

	// ---- Ember: a small volcano among basalt columns ----

	private void ember(int cx, int cz) {
		int radius = 11;

		for (int x = cx - radius; x <= cx + radius; x++) {
			for (int z = cz - radius; z <= cz + radius; z++) {
				double r = Math.sqrt((x - cx) * (x - cx) + (z - cz) * (z - cz)) + noise(x / 3.0, z / 3.0, 21) * 1.6;

				if (r > radius) {
					continue;
				}

				int height = (int) (15.0 * Math.pow(1.0 - r / radius, 0.8));
				boolean crater = r < 3.4;

				if (crater) {
					height = 8;
				}

				double angle = Math.atan2(z - cz, x - cx);
				boolean vein = !crater && Math.abs(Math.sin(angle * 2.5 + r * 0.25)) < 0.16;

				for (int y = 1; y <= height; y++) {
					double h = hash(x, y, z);
					put(x, y, z, vein ? (h < 0.35 ? SHROOMLIGHT : MAGMA) : h < 0.45 ? BLACKSTONE : h < 0.9 ? SMOOTH_BASALT : BLACK_BRICKS);
				}

				if (crater) {
					put(x, height, z, MAGMA);
					put(x, height + 1, z, LAVA);
				}
			}
		}

		sealCrater(cx, cz);

		int[][] clusters = {{40, 14, 9}, {14, 40, 11}, {38, 27, 6}, {27, 38, 7}, {11, 25, 5}, {25, 11, 6}};

		for (int[] cluster : clusters) {
			basaltColumns(cluster[0], cluster[1], cluster[2]);
		}
	}

	/** Makes sure lava in the crater has a solid wall on every side, so it can never run out. */
	private void sealCrater(int cx, int cz) {
		for (int x = cx - 6; x <= cx + 6; x++) {
			for (int z = cz - 6; z <= cz + 6; z++) {
				if (get(x, 9, z) != LAVA && (get(x - 1, 9, z) == LAVA || get(x + 1, 9, z) == LAVA
						|| get(x, 9, z - 1) == LAVA || get(x, 9, z + 1) == LAVA)) {
					column(x, 1, 10, z, BLACKSTONE);
				}
			}
		}
	}

	private void basaltColumns(int cx, int cz, int tallest) {
		for (int x = cx - 3; x <= cx + 3; x++) {
			for (int z = cz - 3; z <= cz + 3; z++) {
				double r = Math.sqrt((x - cx) * (x - cx) + (z - cz) * (z - cz));

				if (r > 3.2 || onRoad(x, z)) {
					continue;
				}

				// Neighbouring pairs share a height, which reads as thick natural columns.
				int height = Math.max(1, (int) (tallest - r * 2.2 + hash(x >> 1, 31, z >> 1) * 4.0));
				column(x, 1, height, z, BASALT);
				put(x, height, z, hash(x, 32, z) < 0.12 ? SHROOMLIGHT : SMOOTH_BASALT);
			}
		}
	}

	// ---- Frost: a burst of giant crystals ----

	private void frost(int cx, int cz) {
		Painter ice = (x, y, z) -> {
			double h = hash(x, y, z);
			return y < 1 ? null : h < 0.06 ? SEA_LANTERN : h < 0.4 ? BLUE_ICE : h < 0.85 ? PACKED_ICE : GLASS_CYAN;
		};
		double[][] crystals = {
				{0, 0, 2, 22, -1, 3.0}, {3, -2, 9, 15, -5, 2.2}, {-3, 2, -10, 14, 4, 2.2}, {1, 4, 3, 13, 11, 2.0},
				{-2, -4, -5, 16, -11, 2.1}, {5, 2, 13, 8, 5, 1.7}, {-5, -1, -13, 7, -4, 1.6}, {0, -5, 4, 8, -13, 1.5}};

		for (double[] c : crystals) {
			spike(cx + c[0], 0, cz + c[1], cx + c[2], c[3], cz + c[4], c[5], 0.5, ice);
		}

		for (int i = 0; i < 9; i++) {
			int x = -(13 + (int) (hash(i, 41, 0) * 30.0));
			int z = -(13 + (int) (hash(i, 42, 0) * 30.0));
			double r = radius(x, z);
			double fromCenter = Math.sqrt((x - cx) * (x - cx) + (z - cz) * (z - cz));

			if (r > MOAT_OUTER + 4 && r < 44 && fromCenter > 14.0) {
				int height = 4 + (int) (hash(i, 43, 0) * 6.0);
				spike(x, 0, z, x + hash(i, 44, 0) * 3.0 - 1.5, height, z + hash(i, 45, 0) * 3.0 - 1.5, 1.5, 0.5, ice);
			}
		}

		// Broken calcite arches to hide behind.
		arch(-40, -15, true);
		arch(-15, -40, false);
	}

	private void arch(int cx, int cz, boolean alongX) {
		for (int i = -5; i <= 5; i++) {
			int top = (int) Math.round(Math.sqrt(Math.max(0.0, 30.0 - i * i)) * 1.3);

			for (int y = 1; y <= top; y++) {
				if (y >= top - 1 || Math.abs(i) >= 4) {
					for (int w = 0; w <= 1; w++) {
						if (hash(i, y, cx) > 0.08) {
							put(alongX ? cx + i : cx + w, y, alongX ? cz + w : cz + i, hash(i, y, w) < 0.3 ? SNOW : CALCITE);
						}
					}
				}
			}
		}
	}

	// ---- Verdant: an ancient tree ----

	private void verdant(int cx, int cz) {
		Painter wood = (x, y, z) -> y < 1 && radius(x, z) < 1 ? null : WOOD;
		spike(cx, 0, cz, cx + 1, 9, cz, 3.0, 2.3, wood);
		spike(cx + 1, 9, cz, cx - 1, 18, cz + 1, 2.3, 1.6, wood);

		// Roots arch over the ground, leaving gaps to run through.
		for (int i = 0; i < 7; i++) {
			double angle = Math.PI * 2.0 * i / 7.0 + 0.3;
			double dx = Math.cos(angle);
			double dz = Math.sin(angle);
			spike(cx + dx * 2, 4, cz + dz * 2, cx + dx * 7, 4.5, cz + dz * 7, 1.3, 1.0, wood);
			spike(cx + dx * 7, 4.5, cz + dz * 7, cx + dx * 11, 0, cz + dz * 11, 1.0, 0.8, wood);
		}

		double[][] crowns = {{0, 21, 0, 8.5, 4.2}, {8, 17, 3, 5.5, 3.0}, {-7, 18, -4, 5.5, 3.0}, {2, 17, -8, 5.0, 2.8},
				{-3, 16, 8, 5.5, 2.8}, {1, 25, 1, 5.0, 2.8}};

		for (double[] c : crowns) {
			spike(cx, 13, cz, cx + c[0], c[1], cz + c[2], 1.1, 0.8, wood);
		}

		for (double[] c : crowns) {
			ball(cx + c[0], c[1] + 1, cz + c[2], c[3], c[4], c[3], (x, y, z) -> {
				if (get(x, y, z) == WOOD || hash(x, y, z) < 0.07) {
					return null;
				}

				double n = noise(x / 3.0 + y, z / 3.0, 51);
				return n > 0.62 ? LEAVES_FLOWER : n > 0.36 ? LEAVES_PINK : LEAVES_AZALEA;
			});
		}

		// Glowing fruit on chains below the canopy.
		for (int x = cx - 13; x <= cx + 13; x++) {
			for (int z = cz - 13; z <= cz + 13; z++) {
				if (hash(x, 52, z) < 0.045) {
					for (int y = 20; y >= 9; y--) {
						if (get(x, y, z) == AIR && isLeaf(get(x, y + 1, z))) {
							put(x, y, z, CHAIN);
							put(x, y - 1, z, hash(x, 53, z) < 0.5 ? VERDANT_LIGHT : SHROOMLIGHT);
							break;
						}
					}
				}
			}
		}

		pond(-40, 16, 5.0);
		mound(-15, 40, 5.5, 4);
		mound(-38, 30, 4.5, 3);
		mound(-28, 39, 4.0, 5);
	}

	private static boolean isLeaf(Mat mat) {
		return mat == LEAVES_PINK || mat == LEAVES_AZALEA || mat == LEAVES_FLOWER;
	}

	private void pond(int cx, int cz, double size) {
		for (int x = cx - 7; x <= cx + 7; x++) {
			for (int z = cz - 7; z <= cz + 7; z++) {
				double r = Math.sqrt((x - cx) * (x - cx) + (z - cz) * (z - cz)) + noise(x / 2.0, z / 2.0, 54) * 1.5;

				if (r <= size) {
					put(x, -1, z, hash(x, 55, z) < 0.15 ? VERDANT_LIGHT : MUD);
					put(x, 0, z, WATER);
				} else if (r <= size + 1.3) {
					put(x, 0, z, MOSSY_BRICKS);
				}
			}
		}
	}

	private void mound(int cx, int cz, double size, int height) {
		ball(cx, 0, cz, size, height, size, (x, y, z) -> y < 1 || onRoad(x, z) ? null
				: hash(x, y, z) < 0.12 ? ROOTS : hash(x, y, z) < 0.25 ? MOSSY_BRICKS : MOSS);
		ball(cx, height + 1.0, cz, 2.4, 1.6, 2.4, (x, y, z) -> hash(x, y, z) < 0.2 ? LEAVES_FLOWER : LEAVES_AZALEA);
	}

	// ---- Void: a broken ring and floating steps ----

	private void voidQuarter(int cx, int cz) {
		// The ring stands across the diagonal, so it faces the dais.
		for (int i = 0; i < 360; i += 2) {
			double angle = Math.toRadians(i);

			if (i > 52 && i < 82 || i > 128 && i < 140) {
				continue;
			}

			double across = Math.cos(angle) * 10.0;
			double x = cx + across * 0.7071;
			double y = 10.5 + Math.sin(angle) * 10.0;
			double z = cz + across * 0.7071;
			ball(x, y, z, 1.7, 1.7, 1.7, (bx, by, bz) -> by < 1 ? null
					: hash(bx, by, bz) < 0.22 ? CRYING_OBSIDIAN : hash(bx, by, bz) < 0.3 ? AMETHYST : OBSIDIAN);
		}

		// Pieces of the ring that drifted away, and a shimmer where it once was whole.
		ball(cx + 5.5, 24, cz + 3.5, 1.8, 1.3, 1.5, (x, y, z) -> OBSIDIAN);
		ball(cx - 4.5, 23, cz - 5.5, 1.4, 1.2, 1.4, (x, y, z) -> CRYING_OBSIDIAN);

		for (int i = -8; i <= 8; i++) {
			for (int y = 2; y <= 18; y++) {
				double r = Math.sqrt(i * i * 1.0 + (y - 10.5) * (y - 10.5));

				if (r < 8.0 && r > 3.5 && Math.sin(r * 1.7 + Math.atan2(y - 10.5, i) * 3.0) > 0.25) {
					putIfAir((int) Math.round(cx + i * 0.7071), y, (int) Math.round(cz + i * 0.7071), GLASS_PURPLE);
				}
			}
		}

		int[][] steps = {{12, -24, 3, 3}, {14, -31, 6, 3}, {19, -37, 9, 3}, {27, -40, 12, 4}, {35, -35, 15, 4},
				{40, -26, 12, 3}, {42, -17, 8, 3}, {36, -12, 4, 3}};

		for (int[] s : steps) {
			floatingStep(s[0], s[1], s[2], s[3]);
		}

		int[][] shards = {{16, -16, 6}, {33, -22, 7}, {22, -33, 8}, {44, -12, 5}, {12, -44, 6}};

		for (int[] s : shards) {
			spike(s[0], 0, s[1], s[0] + 1.5, s[2], s[1] - 1.0, 1.4, 0.5,
					(x, y, z) -> y < 1 || onRoad(x, z) ? null : hash(x, y, z) < 0.15 ? PEARL_LIGHT : AMETHYST);
		}
	}

	private void floatingStep(int cx, int centerZ, int top, int size) {
		for (int x = cx - size; x <= cx + size; x++) {
			for (int z = centerZ - size; z <= centerZ + size; z++) {
				double r = Math.sqrt((x - cx) * (x - cx) + (z - centerZ) * (z - centerZ)) + hash(x, 61, z) * 0.7;

				if (r <= size) {
					int depth = (int) ((size - r) * 1.1);
					column(x, Math.max(1, top - depth), top, z, END_STONE);
					put(x, top, z, r > size - 1.0 ? PURPUR : END_BRICKS);
				}
			}
		}

		put(cx, top, centerZ, PEARL_LIGHT);
	}

	// ---- Raised walkway with arches and stairs ----

	private void walkway() {
		for (int x = -WALK_OUTER - 1; x <= WALK_OUTER + 1; x++) {
			for (int z = -WALK_OUTER - 1; z <= WALK_OUTER + 1; z++) {
				double r = radius(x, z);

				if (r < WALK_INNER - 0.5 || r > WALK_OUTER + 0.5) {
					continue;
				}

				double degrees = Math.toDegrees(Math.atan2(z, x)) + 360.0;
				double offset = Math.abs(degrees % 15.0 - 7.5); // 7.5 at a pillar, 0 mid-arch
				boolean rim = r < WALK_INNER + 0.5 || r > WALK_OUTER - 0.5;
				boolean road = Math.min(Math.abs(x), Math.abs(z)) <= ROAD + 1;
				int archTop = WALK_Y - 1 - (int) (Math.pow(offset / 7.5, 4.0) * 5.0);

				if (offset > 6.3 && !road) {
					for (int y = 1; y < WALK_Y; y++) {
						put(x, y, z, y == 1 || y == WALK_Y - 2 ? DEEP_CHISELED : masonry(x, y, z));
					}
				} else if (rim && !road) {
					for (int y = archTop; y < WALK_Y; y++) {
						putIfAir(x, y, z, masonry(x, y, z));
					}
				}

				put(x, WALK_Y, z, rim ? DEEP_CHISELED : hash(x, 8, z) < 0.15 ? DEEP_TILES_CRACKED : DEEP_TILES);

				if (rim && offset > 3.0) {
					put(x, WALK_Y + 1, z, DEEP_WALL);
				}

				if (rim && offset > 7.1) {
					put(x, WALK_Y + 2, z, light(quarter(x, z)));
				}

				if (!rim && offset < 0.5) {
					put(x, WALK_Y, z, light(quarter(x, z)));
				}
			}
		}

		// Two stairways per quarter lead up from the inside.
		for (int i = 0; i < 4; i++) {
			stairway(i, 20);
			stairway(i, -20);
		}
	}

	/** Runs straight along X or Z toward the walkway, offset sideways from the road. */
	private void stairway(int direction, int side) {
		int reach = (int) Math.sqrt(WALK_INNER * WALK_INNER - side * side);

		for (int step = 1; step <= WALK_Y; step++) {
			int along = reach - WALK_Y + step;

			for (int w = -1; w <= 1; w++) {
				int x = direction == 0 ? along : direction == 1 ? -along : side + w;
				int z = direction == 2 ? along : direction == 3 ? -along : side + w;
				Mat stair = direction == 0 ? STAIR_EAST : direction == 1 ? STAIR_WEST : direction == 2 ? STAIR_SOUTH : STAIR_NORTH;

				for (int y = Math.max(1, step - 3); y < step; y++) {
					put(x, y, z, masonry(x, y, z));
				}

				put(x, step, z, stair);

				// Clear headroom, including any railing in the way.
				for (int y = step + 1; y <= step + 4; y++) {
					put(x, y, z, AIR);
				}
			}
		}

		// Open the railing and close the last gap between the stairs and the curved walkway.
		for (int w = -1; w <= 1; w++) {
			for (int extra = 1; extra <= 3; extra++) {
				int along = reach + extra;
				int x = direction == 0 ? along : direction == 1 ? -along : side + w;
				int z = direction == 2 ? along : direction == 3 ? -along : side + w;

				if (radius(x, z) < WALK_OUTER - 0.5) {
					put(x, WALK_Y, z, DEEP_TILES);
					put(x, WALK_Y + 1, z, AIR);
					put(x, WALK_Y + 2, z, AIR);
				}
			}
		}
	}

	// ---- Stands and outer wall ----

	private void stands() {
		for (int x = -RADIUS; x <= RADIUS; x++) {
			for (int z = -RADIUS; z <= RADIUS; z++) {
				double r = radius(x, z);

				if (r < STANDS - 0.5 || r > 73.5) {
					continue;
				}

				double degrees = Math.toDegrees(Math.atan2(z, x)) + 360.0;
				double bay = degrees % 7.5;
				Quarter quarter = quarter(x, z);

				// Parts of the wall have collapsed; the breaks are lower but never open.
				double ruin = noise(Math.cos(Math.toRadians(degrees)) * 5.0 + 20.0, Math.sin(Math.toRadians(degrees)) * 5.0 + 20.0, 71);
				int top = WALL_TOP - (ruin > 0.62 ? (int) ((ruin - 0.62) * 26.0 + hash(x, 72, z) * 2.0) : 0);

				if (r < WALL - 0.5) {
					int row = (int) Math.round(r) - STANDS;
					int height = 4 + row;

					for (int y = 1; y < height; y++) {
						put(x, y, z, masonry(x, y, z));
					}

					boolean aisle = bay < 1.1;

					if (row == 0) {
						put(x, height, z, DEEP_CHISELED);
						put(x, 2, z, bay > 3.2 && bay < 4.4 ? light(quarter) : masonry(x, 2, z));
					} else {
						put(x, height, z, aisle ? DEEP_TILES : stairOutward(x, z));
					}

					continue;
				}

				for (int y = 1; y <= top; y++) {
					boolean window = y >= 13 && y <= 16 && bay > 2.4 && bay < 5.4 && !(y == 16 && (bay < 3.2 || bay > 4.6));
					boolean band = y == 11 || y == 18;
					boolean frame = y >= 12 && y <= 17 && bay > 1.6 && bay < 6.2;

					if (window) {
						// Coloured glass in the middle of the wall only, so the windows look deep.
						put(x, y, z, r > 71.0 && r < 72.2 ? glass(quarter) : AIR);
					} else {
						put(x, y, z, band ? DEEP_CHISELED : frame ? DEEP_POLISHED : masonry(x, y, z));
					}
				}

				if (top == WALL_TOP && r > 71.5 && bay % 2.5 < 1.3) {
					column(x, top + 1, top + 2, z, masonry(x, top, z));
				}

				// Long banners between the windows.
				if (r < WALL + 0.6 && (bay < 0.9 || bay > 6.9) && top > 15) {
					column(x, 12, 17, z, banner(quarter));
					put(x, 15, z, GOLD);
				}
			}
		}

		// Braziers along the front of the stands.
		for (int i = 0; i < 24; i++) {
			double angle = Math.toRadians(i * 15.0 + 7.5);
			int x = (int) Math.round(Math.cos(angle) * 63.0);
			int z = (int) Math.round(Math.sin(angle) * 63.0);
			put(x, 5, z, GILDED);
			put(x, 6, z, z < 0 ? SOUL_CAMPFIRE : CAMPFIRE);
		}
	}

	private static Mat stairOutward(int x, int z) {
		if (Math.abs(x) > Math.abs(z)) {
			return x > 0 ? STAIR_EAST : STAIR_WEST;
		}

		return z > 0 ? STAIR_SOUTH : STAIR_NORTH;
	}

	// ---- Four gatehouses at the ends of the roads ----

	private void gates() {
		for (int direction = 0; direction < 4; direction++) {
			for (int side = -1; side <= 1; side += 2) {
				tower(direction, side * 9);
			}

			// The gate itself: a tall pointed arch, closed with chains and glass.
			for (int across = -6; across <= 6; across++) {
				for (int depth = 62; depth <= 72; depth++) {
					double opening = 11.0 - Math.pow(Math.abs(across) / 4.6, 2.4) * 8.0;

					for (int y = 1; y <= 21; y++) {
						Mat mat;

						if (Math.abs(across) <= 4 && y <= opening) {
							mat = depth < 69 ? AIR : depth == 69 ? (across % 2 == 0 ? CHAIN : AIR) : depth == 70 ? gateGlass(direction, y) : DEEP_BRICKS;
						} else if (Math.abs(across) <= 5 && y <= opening + 1.6) {
							mat = depth <= 63 ? GOLD : DEEP_POLISHED;
						} else {
							mat = y == 15 || y == 21 ? DEEP_CHISELED : hash(across, y, depth) < 0.2 ? DEEP_BRICKS_CRACKED : DEEP_BRICKS;
						}

						// The gatehouse steps back as it rises.
						if (y > 15 && depth < 65) {
							continue;
						}

						place(direction, across, y, depth, mat);
					}

					if (depth == 65 || depth == 72) {
						place(direction, across, 22, depth, across % 2 == 0 ? DEEP_BRICKS : AIR);
					}
				}
			}

			// A round crest above the arch.
			for (int across = -2; across <= 2; across++) {
				for (int y = -2; y <= 2; y++) {
					if (across * across + y * y <= 5) {
						place(direction, across, 18 + y, 65, Math.abs(across) + Math.abs(y) <= 1 ? SEA_LANTERN : GOLD);
					}
				}
			}
		}
	}

	private static Mat gateGlass(int direction, int y) {
		Mat[] order = {GLASS_ORANGE, GLASS_CYAN, GLASS_LIME, GLASS_PURPLE};
		return y % 4 == 0 ? SEA_LANTERN : order[direction];
	}

	/** Directions: 0 east, 1 west, 2 south, 3 north. Across runs sideways, depth away from the center. */
	private void place(int direction, int across, int y, int depth, Mat mat) {
		switch (direction) {
			case 0 -> put(depth, y, across, mat);
			case 1 -> put(-depth, y, across, mat);
			case 2 -> put(across, y, depth, mat);
			default -> put(across, y, -depth, mat);
		}
	}

	private void tower(int direction, int offset) {
		for (int across = -5; across <= 5; across++) {
			for (int depth = -5; depth <= 5; depth++) {
				double r = Math.sqrt(across * across + depth * depth);

				if (r > 5.0) {
					continue;
				}

				int a = offset + across;
				int d = 68 + depth;
				boolean shell = r > 3.6;

				for (int y = 1; y <= 27; y++) {
					boolean slit = shell && y % 8 >= 4 && y % 8 <= 6 && (across == 0 || depth == 0);
					Mat mat = y == 10 || y == 19 || y == 27 ? DEEP_CHISELED : slit ? SEA_LANTERN
							: hash(a, y, d) < 0.2 ? DEEP_BRICKS_CRACKED : DEEP_BRICKS;
					place(direction, a, y, d, mat);
				}

				if (shell && (across + depth) % 2 == 0) {
					place(direction, a, 28, d, DEEP_BRICKS);
				}

				// A tall roof in gold-ribbed dark tile.
				int roof = (int) ((4.6 - r) * 3.2);

				for (int y = 28; y < 28 + roof; y++) {
					place(direction, a, y, d, across == 0 || depth == 0 ? GOLD : DEEP_TILES);
				}
			}
		}

		place(direction, offset, 43, 68, END_ROD);
	}

	// ---- Leaning spires on the diagonals, one per element ----

	private void spires() {
		for (int sx = -1; sx <= 1; sx += 2) {
			for (int sz = -1; sz <= 1; sz += 2) {
				Quarter quarter = quarter(sx, sz);
				Painter stone = (x, y, z) -> y < 1 || radius(x, z) < STANDS + 1 && y < 14 ? null
						: hash(x, y, z) < 0.1 ? light(quarter) : masonry(x, y, z);

				// Curves outward and back in, like a claw.
				spike(49 * sx, 0, 49 * sz, 51 * sx, 20, 51 * sz, 4.2, 3.4, stone);
				spike(51 * sx, 20, 51 * sz, 48 * sx, 36, 48 * sz, 3.4, 2.0, stone);
				spike(48 * sx, 36, 48 * sz, 41 * sx, 47, 41 * sz, 2.0, 0.5, stone);

				// The elemental gem it holds, hanging in the air.
				int gx = 42 * sx;
				int gz = 42 * sz;

				for (int x = -4; x <= 4; x++) {
					for (int y = -6; y <= 6; y++) {
						for (int z = -4; z <= 4; z++) {
							double shape = Math.abs(x) / 3.4 + Math.abs(y) / 5.6 + Math.abs(z) / 3.4;

							if (shape <= 1.0) {
								put(gx + x, 36 + y, gz + z, shape < 0.55 ? light(quarter) : glass(quarter));
							}
						}
					}
				}
			}
		}
	}

	// ---- The crown over the dais ----

	private void crown() {
		for (int sx = -1; sx <= 1; sx += 2) {
			for (int sz = -1; sz <= 1; sz += 2) {
				Quarter quarter = quarter(sx, sz);

				for (int i = 0; i <= 90; i++) {
					double t = i / 90.0;
					double r = 20.0 + 7.5 * Math.sin(Math.PI * t) - 11.5 * t * t;
					double size = 2.5 - 1.6 * t;
					double lean = t * 0.35; // a slight twist, so the ribs spiral upward
					double angle = Math.atan2(sz, sx) + lean;
					ball(Math.cos(angle) * r, t * 33.0, Math.sin(angle) * r, size, size, size, (x, y, z) -> y < 1 ? null : rib(quarter, x, y, z));
				}
			}
		}

		// A gold halo at the tips of the ribs, open in the middle for the beam.
		for (int x = -11; x <= 11; x++) {
			for (int z = -11; z <= 11; z++) {
				double r = radius(x, z);

				if (r >= 7.6 && r <= 9.6) {
					put(x, 33, z, r > 9.0 || r < 8.2 ? GOLD : SEA_LANTERN);

					if (r > 8.2 && r < 9.0 && (x + z) % 2 == 0) {
						put(x, 34, z, END_ROD);
					}

					if (r < 8.2 && hash(x, 81, z) < 0.45) {
						int length = 2 + (int) (hash(x, 82, z) * 5.0);

						for (int i = 1; i < length; i++) {
							put(x, 33 - i, z, CHAIN);
						}

						put(x, 33 - length, z, LANTERN_HANGING);
					}
				}
			}
		}
	}

	private static Mat rib(Quarter quarter, int x, int y, int z) {
		double h = hash(x, y, z);

		return switch (quarter) {
			case EMBER -> h < 0.14 ? SHROOMLIGHT : h < 0.3 ? MAGMA : h < 0.7 ? BLACKSTONE : SMOOTH_BASALT;
			case FROST -> h < 0.1 ? SEA_LANTERN : h < 0.5 ? BLUE_ICE : h < 0.85 ? PACKED_ICE : CALCITE;
			case VERDANT -> h < 0.1 ? VERDANT_LIGHT : h < 0.55 ? WOOD : h < 0.8 ? MOSS : LEAVES_FLOWER;
			case VOID -> h < 0.1 ? PEARL_LIGHT : h < 0.3 ? CRYING_OBSIDIAN : h < 0.4 ? AMETHYST : OBSIDIAN;
		};
	}

	// ---- Supply crates ----

	private void crates() {
		int[][] spots = {
				{7, 7}, {-7, 7}, {7, -7}, {-7, -7},
				{40, 14}, {14, 40}, {38, 27}, {27, 38}, {25, 11}, {33, 12},
				{-40, -12}, {-12, -38}, {-36, -30}, {-30, -36}, {-14, -24}, {-24, -12},
				{-15, 36}, {-38, 24}, {-24, 32}, {-33, 20}, {-12, 24}, {-46, 12},
				{12, -24}, {19, -37}, {35, -35}, {27, -40}, {42, -17}, {31, -12},
				{51, 8}, {51, -8}, {-51, 8}, {-51, -8}, {8, 51}, {-8, 51}, {8, -51}, {-8, -51}};

		for (int[] spot : spots) {
			int y = 20;

			while (y > 1 && !isGround(get(spot[0], y - 1, spot[1]))) {
				y--;
			}

			put(spot[0], y, spot[1], CRATE);
		}
	}

	private static boolean isGround(Mat mat) {
		return mat != AIR && mat != DEEP_WALL && mat != CHAIN && mat != END_ROD && !isLeaf(mat);
	}

	/** Small islands in the corners, just outside the walls. */
	private void driftingRocks() {
		int[][] rocks = {{62, 62, -4, 8}, {-62, 62, 3, 8}, {62, -62, 5, 8}, {-62, -62, -2, 8}};

		for (int[] rock : rocks) {
			int cx = rock[0];
			int cz = rock[1];
			int top = rock[2];
			Quarter quarter = quarter(cx, cz);

			for (int x = cx - 9; x <= cx + 9; x++) {
				for (int z = cz - 9; z <= cz + 9; z++) {
					double r = Math.sqrt((x - cx) * (x - cx) + (z - cz) * (z - cz)) + noise(x / 2.5, z / 2.5, 91) * 2.5;

					if (r > rock[3] || radius(x, z) < 77.0) {
						continue;
					}

					int depth = 2 + (int) ((rock[3] - r) * 1.5 + hash(x, 92, z) * 2.0);

					for (int y = top - depth; y < top; y++) {
						put(x, y, z, hash(x, y, z) < 0.3 ? TUFF : DEEPSLATE);
					}

					put(x, top, z, quarterFloor(x, z));
				}
			}

			spike(cx, top, cz, cx + 1, top + 9, cz, 1.6, 0.5, (x, y, z) -> y <= top ? null : rib(quarter, x, y, z));
		}
	}
}
