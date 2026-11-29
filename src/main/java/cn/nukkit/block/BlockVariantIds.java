package cn.nukkit.block;

/** Compatibility boundary between historic per-variant IDs and the core's shared block IDs. */
public final class BlockVariantIds {
    private BlockVariantIds() {
    }

    public static int canonicalFullId(int id, int data) {
        int fullId = ColoredBlockIds.canonicalFullId(id, data);
        return fullId == (id << Block.DATA_BITS | data) ? CopperBlockIds.canonicalFullId(id, data) : fullId;
    }

    public static boolean isShared(int id) {
        return ColoredBlockIds.isShared(id) || CopperBlockIds.isShared(id);
    }

    public static int stateData(int id, int data) {
        return CopperBlockIds.stateData(id, ColoredBlockIds.stateData(id, data));
    }
}
