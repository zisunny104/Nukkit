package cn.nukkit.test;

import cn.nukkit.block.Block;
import cn.nukkit.block.BlockID;
import cn.nukkit.block.BlockSlab;
import cn.nukkit.level.GlobalBlockPalette;
import cn.nukkit.level.Level;
import cn.nukkit.level.format.leveldb.BlockStateMapping;
import cn.nukkit.math.BlockFace;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SlabPlacementTest {
    @Test
    void modernAndLegacySlabsMergeBelowAnUpperSlab() {
        Block.init();
        assertMerge(BlockID.WHITE_WOOL_SLAB, 0, BlockID.WHITE_WOOL_DOUBLE_SLAB);
        assertMerge(BlockID.TUFF_SLAB, 0, BlockID.TUFF_DOUBLE_SLAB);
        assertMerge(BlockID.WOODEN_SLAB, 1, BlockID.DOUBLE_WOODEN_SLAB);
    }

    private void assertMerge(int id, int variant, int doubleId) {
        BlockSlab hand = (BlockSlab) Block.get(id, variant);
        BlockSlab target = (BlockSlab) Block.get(id, variant);
        target.setTopBit(true);
        hand.level = mock(Level.class);
        assertTrue(hand.canMergeAgainst(target, BlockFace.DOWN));
        assertFalse(hand.canMergeAgainst(target, BlockFace.UP));
        if (id == BlockID.WOODEN_SLAB) {
            assertFalse(hand.canMergeAgainst(Block.get(id, 8), BlockFace.DOWN));
        }
        when(hand.level.setBlock(eq(target), argThat(b -> b.getId() == doubleId && b.getDamage() == variant), eq(true)))
                .thenReturn(true);
        assertTrue(hand.place(null, Block.get(BlockID.AIR), target, BlockFace.DOWN, 0.5, 0, 0.5, null));
        verify(hand.level).setBlock(eq(target), argThat(b -> b.getId() == doubleId && b.getDamage() == variant), eq(true));
    }

    @Test
    void modernSlabsMapToNamedBedrockSaveStates() {
        Block.init();
        if (GlobalBlockPalette.getCurrentBlockPalette().getLegacyToRuntimeIdMap().isEmpty()) {
            GlobalBlockPalette.init();
        }
        var mapping = BlockStateMapping.get();
        var lower = mapping.getState(BlockID.WHITE_WOOL_SLAB, 0).getVanillaState();
        var upper = mapping.getState(BlockID.WHITE_WOOL_SLAB, 1).getVanillaState();
        assertEquals("minecraft:white_wool_slab", lower.getString("name"));
        assertEquals(lower.getString("name"), upper.getString("name"));
        assertNotEquals(lower.getCompound("states"), upper.getCompound("states"));
        assertEquals("minecraft:white_wool_double_slab",
                mapping.getState(BlockID.WHITE_WOOL_DOUBLE_SLAB, 0).getVanillaState().getString("name"));
    }
}
