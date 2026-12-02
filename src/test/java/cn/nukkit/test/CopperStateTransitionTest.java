package cn.nukkit.test;

import cn.nukkit.block.Block;
import cn.nukkit.block.BlockCopperDoor;
import cn.nukkit.block.BlockID;
import cn.nukkit.block.Oxidizable;
import cn.nukkit.block.Waxable;
import cn.nukkit.block.properties.OxidizationLevel;
import cn.nukkit.level.Level;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CopperStateTransitionTest {
    @Test
    void waxingAndOxidationKeepSlabAndTrapdoorShape() {
        Block.init();
        checkMetadata(BlockID.CUT_COPPER_SLAB, BlockID.EXPOSED_CUT_COPPER_SLAB,
                BlockID.WAXED_CUT_COPPER_SLAB, 1);
        checkMetadata(BlockID.DOUBLE_CUT_COPPER_SLAB, BlockID.EXPOSED_DOUBLE_CUT_COPPER_SLAB,
                BlockID.WAXED_DOUBLE_CUT_COPPER_SLAB, 1);
        checkMetadata(BlockID.COPPER_TRAPDOOR, BlockID.EXPOSED_COPPER_TRAPDOOR,
                BlockID.WAXED_COPPER_TRAPDOOR, 15);
    }

    private static void checkMetadata(int id, int oxidized, int waxed, int metadata) {
        Block original = Block.get(id, metadata);
        Level level = mock(Level.class);
        original.level = level;
        when(level.setBlock(same(original), any(Block.class))).thenReturn(true);

        assertTrue(((Oxidizable) original).setOxidizationLevel(OxidizationLevel.EXPOSED));
        assertTrue(((Waxable) original).setWaxed(true));

        verify(level).setBlock(same(original), argThat(block -> block.getId() == oxidized && block.getDamage() == metadata));
        verify(level).setBlock(same(original), argThat(block -> block.getId() == waxed && block.getDamage() == metadata));
    }

    @Test
    void doorOxidationAndWaxingRetainBothHalves() {
        Block.init();
        BlockCopperDoor lower = spy((BlockCopperDoor) Block.get(BlockID.COPPER_DOOR_BLOCK, 6));
        BlockCopperDoor upper = spy((BlockCopperDoor) Block.get(BlockID.COPPER_DOOR_BLOCK, 9));
        Level level = mock(Level.class);
        lower.level = level;
        upper.level = level;
        doReturn(upper).when(lower).up();
        doReturn(lower).when(upper).down();
        when(level.setBlock(any(), any(Block.class), eq(false), eq(false))).thenReturn(true);

        assertTrue(upper.setWaxed(true));
        assertTrue(lower.applyOxidizedState(lower, lower.getStateWithOxidizationLevel(OxidizationLevel.EXPOSED)));

        verifyDoorHalf(level, lower, BlockID.WAXED_COPPER_DOOR_BLOCK, 6);
        verifyDoorHalf(level, upper, BlockID.WAXED_COPPER_DOOR_BLOCK, 9);
        verifyDoorHalf(level, lower, BlockID.EXPOSED_COPPER_DOOR_BLOCK, 6);
        verifyDoorHalf(level, upper, BlockID.EXPOSED_COPPER_DOOR_BLOCK, 9);
    }

    private static void verifyDoorHalf(Level level, Block original, int id, int metadata) {
        verify(level).setBlock(same(original), argThat(block -> block.getId() == id && block.getDamage() == metadata),
                eq(false), eq(false));
    }
}
