package cn.nukkit.block;

import cn.nukkit.utils.DyeColor;

/** Shared block IDs for color variants, with adapters for the old per-color IDs. */
public final class ColoredBlockIds implements BlockID {
    private static final int[][] ORIGINAL_IDS = {
        {WHITE_CONCRETE_SLAB,
                ORANGE_CONCRETE_SLAB,
                MAGENTA_CONCRETE_SLAB,
                LIGHT_BLUE_CONCRETE_SLAB,
                YELLOW_CONCRETE_SLAB,
                LIME_CONCRETE_SLAB,
                PINK_CONCRETE_SLAB,
                GRAY_CONCRETE_SLAB,
                LIGHT_GRAY_CONCRETE_SLAB,
                CYAN_CONCRETE_SLAB,
                PURPLE_CONCRETE_SLAB,
                BLUE_CONCRETE_SLAB,
                BROWN_CONCRETE_SLAB,
                GREEN_CONCRETE_SLAB,
                RED_CONCRETE_SLAB,
                BLACK_CONCRETE_SLAB},
        {WHITE_CONCRETE_DOUBLE_SLAB,
                ORANGE_CONCRETE_DOUBLE_SLAB,
                MAGENTA_CONCRETE_DOUBLE_SLAB,
                LIGHT_BLUE_CONCRETE_DOUBLE_SLAB,
                YELLOW_CONCRETE_DOUBLE_SLAB,
                LIME_CONCRETE_DOUBLE_SLAB,
                PINK_CONCRETE_DOUBLE_SLAB,
                GRAY_CONCRETE_DOUBLE_SLAB,
                LIGHT_GRAY_CONCRETE_DOUBLE_SLAB,
                CYAN_CONCRETE_DOUBLE_SLAB,
                PURPLE_CONCRETE_DOUBLE_SLAB,
                BLUE_CONCRETE_DOUBLE_SLAB,
                BROWN_CONCRETE_DOUBLE_SLAB,
                GREEN_CONCRETE_DOUBLE_SLAB,
                RED_CONCRETE_DOUBLE_SLAB,
                BLACK_CONCRETE_DOUBLE_SLAB},
        {WHITE_CONCRETE_STAIRS,
                ORANGE_CONCRETE_STAIRS,
                MAGENTA_CONCRETE_STAIRS,
                LIGHT_BLUE_CONCRETE_STAIRS,
                YELLOW_CONCRETE_STAIRS,
                LIME_CONCRETE_STAIRS,
                PINK_CONCRETE_STAIRS,
                GRAY_CONCRETE_STAIRS,
                LIGHT_GRAY_CONCRETE_STAIRS,
                CYAN_CONCRETE_STAIRS,
                PURPLE_CONCRETE_STAIRS,
                BLUE_CONCRETE_STAIRS,
                BROWN_CONCRETE_STAIRS,
                GREEN_CONCRETE_STAIRS,
                RED_CONCRETE_STAIRS,
                BLACK_CONCRETE_STAIRS},
        {WHITE_WOOL_SLAB,
                ORANGE_WOOL_SLAB,
                MAGENTA_WOOL_SLAB,
                LIGHT_BLUE_WOOL_SLAB,
                YELLOW_WOOL_SLAB,
                LIME_WOOL_SLAB,
                PINK_WOOL_SLAB,
                GRAY_WOOL_SLAB,
                LIGHT_GRAY_WOOL_SLAB,
                CYAN_WOOL_SLAB,
                PURPLE_WOOL_SLAB,
                BLUE_WOOL_SLAB,
                BROWN_WOOL_SLAB,
                GREEN_WOOL_SLAB,
                RED_WOOL_SLAB,
                BLACK_WOOL_SLAB},
        {WHITE_WOOL_DOUBLE_SLAB,
                ORANGE_WOOL_DOUBLE_SLAB,
                MAGENTA_WOOL_DOUBLE_SLAB,
                LIGHT_BLUE_WOOL_DOUBLE_SLAB,
                YELLOW_WOOL_DOUBLE_SLAB,
                LIME_WOOL_DOUBLE_SLAB,
                PINK_WOOL_DOUBLE_SLAB,
                GRAY_WOOL_DOUBLE_SLAB,
                LIGHT_GRAY_WOOL_DOUBLE_SLAB,
                CYAN_WOOL_DOUBLE_SLAB,
                PURPLE_WOOL_DOUBLE_SLAB,
                BLUE_WOOL_DOUBLE_SLAB,
                BROWN_WOOL_DOUBLE_SLAB,
                GREEN_WOOL_DOUBLE_SLAB,
                RED_WOOL_DOUBLE_SLAB,
                BLACK_WOOL_DOUBLE_SLAB},
        {WHITE_WOOL_STAIRS,
                ORANGE_WOOL_STAIRS,
                MAGENTA_WOOL_STAIRS,
                LIGHT_BLUE_WOOL_STAIRS,
                YELLOW_WOOL_STAIRS,
                LIME_WOOL_STAIRS,
                PINK_WOOL_STAIRS,
                GRAY_WOOL_STAIRS,
                LIGHT_GRAY_WOOL_STAIRS,
                CYAN_WOOL_STAIRS,
                PURPLE_WOOL_STAIRS,
                BLUE_WOOL_STAIRS,
                BROWN_WOOL_STAIRS,
                GREEN_WOOL_STAIRS,
                RED_WOOL_STAIRS,
                BLACK_WOOL_STAIRS},
        {YELLOW_POPLAR_LEAVES, ORANGE_POPLAR_LEAVES, RED_POPLAR_LEAVES}
    };
    // The lower bits remain dedicated to each group's existing block states.
    private static final int STAIR_STATE_BITS = BlockStairs.CORNER_SHIFT + 3;
    private static final int[] STATE_BITS = {1, 1, STAIR_STATE_BITS, 1, 1, STAIR_STATE_BITS, BlockPoplarLeaves.STATE_BITS};
    private static final int[] COLORS = new int[BLACK_WOOL_STAIRS + 1];
    private static final int[] GROUPS = new int[COLORS.length];

    static {
        for (int group = 0; group < ORIGINAL_IDS.length; group++) {
            for (int color = 0; color < ORIGINAL_IDS[group].length; color++) {
                int id = ORIGINAL_IDS[group][color];
                COLORS[id] = color;
                GROUPS[id] = group + 1;
            }
        }
    }

    private ColoredBlockIds() {
    }

    private static int group(int id) {
        return id >= 0 && id < GROUPS.length ? GROUPS[id] - 1 : -1;
    }

    private static int stateBits(int group) {
        return STATE_BITS[group];
    }

    public static int canonicalFullId(int id, int data) {
        int group = group(id);
        if (group < 0 || id == ORIGINAL_IDS[group][0]) {
            return (id << Block.DATA_BITS) | data;
        }
        int shift = stateBits(group);
        return (ORIGINAL_IDS[group][0] << Block.DATA_BITS) | (COLORS[id] << shift) | (data & ((1 << shift) - 1));
    }

    public static boolean isShared(int id) {
        int group = group(id);
        return group >= 0 && id == ORIGINAL_IDS[group][0];
    }

    static int variantData(int id, int data) {
        return isShared(id) ? data & (15 << stateBits(group(id))) : 0;
    }

    public static int stateData(int id, int data) {
        return isShared(id) ? data & ((1 << stateBits(group(id))) - 1) : data;
    }

    static DyeColor dye(int id, int data) {
        return DyeColor.getByWoolData((data >> stateBits(group(id))) & 15);
    }

    static int originalId(int family, int data) {
        int group = group(family);
        return ORIGINAL_IDS[group][(data >> stateBits(group)) & 15];
    }
}
