package cn.nukkit.block;

import java.util.Arrays;

/** Maps legacy copper variant IDs to metadata for the families that have migrated. */
public final class CopperBlockIds {
    private static final int CHAIN_STATE_BITS = 2;
    private static final int CHAIN_STATE_MASK = (1 << CHAIN_STATE_BITS) - 1;
    private static final int[] CHAIN_VARIANTS = new int[Block.MAX_BLOCK_ID];

    static {
        Arrays.fill(CHAIN_VARIANTS, -1);
        for (int variant = 0; variant < CopperFamilies.CHAIN.length; variant++) {
            CHAIN_VARIANTS[CopperFamilies.CHAIN[variant]] = variant;
        }
    }

    private CopperBlockIds() {
    }

    public static int canonicalFullId(int id, int data) {
        int variant = id >= 0 && id < CHAIN_VARIANTS.length ? CHAIN_VARIANTS[id] : -1;
        if (variant <= 0) {
            return (id << Block.DATA_BITS) | data;
        }
        return (BlockID.COPPER_CHAIN << Block.DATA_BITS) | withVariant(data, variant);
    }

    public static boolean isShared(int id) {
        return id == BlockID.COPPER_CHAIN;
    }

    public static int stateData(int id, int data) {
        return isShared(id) ? data & CHAIN_STATE_MASK : data;
    }

    static int withVariant(int data, int variant) {
        return (data & CHAIN_STATE_MASK) | (variant << CHAIN_STATE_BITS);
    }

    static int variant(int data) {
        return (data >> CHAIN_STATE_BITS) & 7;
    }

    static int originalChainId(int data) {
        return CopperFamilies.CHAIN[variant(data)];
    }
}
