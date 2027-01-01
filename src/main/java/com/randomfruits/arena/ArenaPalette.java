package com.randomfruits.arena;

import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Turns design materials into blocks. The switch has no default, so a missing material will not compile. */
final class ArenaPalette {
	private static final BlockState[] STATES = new BlockState[Mat.values().length];

	static {
		for (Mat mat : Mat.values()) {
			STATES[mat.ordinal()] = create(mat);
		}
	}

	private ArenaPalette() {
	}

	static BlockState state(Mat mat) {
		return STATES[mat.ordinal()];
	}

	private static BlockState create(Mat mat) {
		return switch (mat) {
			case AIR -> plain(Blocks.AIR);
			case DEEPSLATE -> plain(Blocks.DEEPSLATE);
			case TUFF -> plain(Blocks.TUFF);
			case DEEP_TILES -> plain(Blocks.DEEPSLATE_TILES);
			case DEEP_TILES_CRACKED -> plain(Blocks.CRACKED_DEEPSLATE_TILES);
			case DEEP_BRICKS -> plain(Blocks.DEEPSLATE_BRICKS);
			case DEEP_BRICKS_CRACKED -> plain(Blocks.CRACKED_DEEPSLATE_BRICKS);
			case DEEP_POLISHED -> plain(Blocks.POLISHED_DEEPSLATE);
			case DEEP_CHISELED -> plain(Blocks.CHISELED_DEEPSLATE);
			case BLACK_POLISHED -> plain(Blocks.POLISHED_BLACKSTONE);
			case QUARTZ -> plain(Blocks.SMOOTH_QUARTZ);
			case QUARTZ_PILLAR -> plain(Blocks.QUARTZ_PILLAR);
			case GOLD -> plain(Blocks.GOLD_BLOCK);
			case GILDED -> plain(Blocks.GILDED_BLACKSTONE);
			case IRON -> plain(Blocks.IRON_BLOCK);
			case BEACON -> plain(Blocks.BEACON);
			case CLEAR_GLASS -> plain(Blocks.GLASS);
			case DEEP_WALL -> plain(Blocks.DEEPSLATE_BRICK_WALL);
			case CHAIN -> plain(Blocks.IRON_CHAIN);
			case LANTERN -> plain(Blocks.LANTERN);
			case LANTERN_HANGING -> plain(Blocks.LANTERN).setValue(LanternBlock.HANGING, true);
			case SOUL_LANTERN_HANGING -> plain(Blocks.SOUL_LANTERN).setValue(LanternBlock.HANGING, true);
			case CRATE -> plain(Blocks.BARREL);
			case END_ROD -> plain(Blocks.END_ROD);
			case STAIR_NORTH -> stair(Direction.NORTH);
			case STAIR_SOUTH -> stair(Direction.SOUTH);
			case STAIR_WEST -> stair(Direction.WEST);
			case STAIR_EAST -> stair(Direction.EAST);
			case BLACKSTONE -> plain(Blocks.BLACKSTONE);
			case BLACK_BRICKS -> plain(Blocks.POLISHED_BLACKSTONE_BRICKS);
			case BLACK_BRICKS_CRACKED -> plain(Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS);
			case BASALT -> plain(Blocks.BASALT);
			case SMOOTH_BASALT -> plain(Blocks.SMOOTH_BASALT);
			case MAGMA -> plain(Blocks.MAGMA_BLOCK);
			case LAVA -> plain(Blocks.LAVA);
			case SHROOMLIGHT -> plain(Blocks.SHROOMLIGHT);
			case GLASS_ORANGE -> glass(DyeColor.ORANGE);
			case CONCRETE_RED -> concrete(DyeColor.RED);
			case CAMPFIRE -> plain(Blocks.CAMPFIRE);
			case SNOW -> plain(Blocks.SNOW_BLOCK);
			case PACKED_ICE -> plain(Blocks.PACKED_ICE);
			case BLUE_ICE -> plain(Blocks.BLUE_ICE);
			case ICE_BRICKS -> plain(Blocks.PACKED_ICE_BRICKS);
			case CALCITE -> plain(Blocks.CALCITE);
			case CALCITE_BRICKS -> plain(Blocks.POLISHED_CALCITE_BRICKS);
			case SEA_LANTERN -> plain(Blocks.SEA_LANTERN);
			case GLASS_CYAN -> glass(DyeColor.CYAN);
			case CONCRETE_CYAN -> concrete(DyeColor.CYAN);
			case SOUL_CAMPFIRE -> plain(Blocks.SOUL_CAMPFIRE);
			case MOSS -> plain(Blocks.MOSS_BLOCK);
			case MOSSY_BRICKS -> plain(Blocks.MOSSY_STONE_BRICKS);
			case MUD -> plain(Blocks.PACKED_MUD);
			case ROOTS -> plain(Blocks.ROOTED_DIRT);
			case WOOD -> plain(Blocks.DARK_OAK_WOOD);
			case LEAVES_PINK -> leaves(Blocks.CHERRY_LEAVES);
			case LEAVES_AZALEA -> leaves(Blocks.AZALEA_LEAVES);
			case LEAVES_FLOWER -> leaves(Blocks.FLOWERING_AZALEA_LEAVES);
			case VERDANT_LIGHT -> plain(Blocks.VERDANT_FROGLIGHT);
			case WATER -> plain(Blocks.WATER);
			case GLASS_LIME -> glass(DyeColor.LIME);
			case CONCRETE_LIME -> concrete(DyeColor.LIME);
			case OBSIDIAN -> plain(Blocks.OBSIDIAN);
			case CRYING_OBSIDIAN -> plain(Blocks.CRYING_OBSIDIAN);
			case END_STONE -> plain(Blocks.END_STONE);
			case END_BRICKS -> plain(Blocks.END_STONE_BRICKS);
			case PURPUR -> plain(Blocks.PURPUR_BLOCK);
			case PURPUR_PILLAR -> plain(Blocks.PURPUR_PILLAR);
			case AMETHYST -> plain(Blocks.AMETHYST_BLOCK);
			case PEARL_LIGHT -> plain(Blocks.PEARLESCENT_FROGLIGHT);
			case GLASS_PURPLE -> glass(DyeColor.PURPLE);
			case CONCRETE_PURPLE -> concrete(DyeColor.PURPLE);
		};
	}

	private static BlockState plain(Block block) {
		return block.defaultBlockState();
	}

	private static BlockState glass(DyeColor color) {
		return Blocks.STAINED_GLASS.pick(color).defaultBlockState();
	}

	private static BlockState concrete(DyeColor color) {
		return Blocks.CONCRETE.pick(color).defaultBlockState();
	}

	private static BlockState stair(Direction up) {
		return Blocks.DEEPSLATE_TILE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, up);
	}

	private static BlockState leaves(Block block) {
		// Persistent leaves do not decay.
		return block.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
	}
}
