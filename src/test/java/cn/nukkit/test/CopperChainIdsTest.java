package cn.nukkit.test;

import cn.nukkit.block.Block;
import cn.nukkit.block.BlockCopperChain;
import cn.nukkit.block.BlockID;
import cn.nukkit.block.CopperFamilies;
import cn.nukkit.block.properties.OxidizationLevel;
import cn.nukkit.item.Item;
import cn.nukkit.level.GlobalBlockPalette;
import cn.nukkit.level.Level;
import cn.nukkit.level.format.leveldb.BlockStateMapping;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CopperChainIdsTest {
    @Test
    void variantIdsKeepTheirBedrockStateAndItemIdentity() {
        Block.init();
        Item.init();
        if (GlobalBlockPalette.getCurrentBlockPalette().getLegacyToRuntimeIdMap().isEmpty()) {
            GlobalBlockPalette.init();
        }

        String[] stages = {"", "exposed_", "weathered_", "oxidized_"};
        for (int variant = 0; variant < CopperFamilies.CHAIN.length; variant++) {
            int oldId = CopperFamilies.CHAIN[variant];
            int stage = variant % stages.length;
            boolean waxed = variant >= stages.length;
            String name = "minecraft:" + (waxed ? "waxed_" : "") + stages[stage] + "copper_chain";
            Item item = Item.fromString(name);
            assertEquals(255 - oldId, item.getId(), name);
            assertEquals(BlockID.COPPER_CHAIN, item.getBlockId(), name);

            for (int axis = 0; axis < 3; axis++) {
                BlockCopperChain block = (BlockCopperChain) Block.get(oldId, axis);
                assertEquals(BlockID.COPPER_CHAIN, block.getId(), name);
                assertEquals(OxidizationLevel.values()[stage], block.getOxidizationLevel(), name);
                assertEquals(waxed, block.isWaxed(), name);
                assertEquals(255 - oldId, block.toItem().getId(), name);
                assertEquals(axis, block.toItem().getDamage(), name);
                var stored = BlockStateMapping.get().getState(block.getId(), block.getDamage());
                assertEquals(name, stored.getVanillaState().getString("name"));
                assertEquals(new String[]{"y", "x", "z"}[axis],
                        stored.getVanillaState().getCompound("states").getString("pillar_axis"), name);
                int runtimeId = GlobalBlockPalette.getOrCreateRuntimeId(block.getId(), block.getDamage());
                assertEquals(block.getFullId(), GlobalBlockPalette.getLegacyFullId(runtimeId), name);
                var loaded = BlockStateMapping.get().getState(stored.getRuntimeId());
                assertEquals(block.getId(), loaded.getLegacyId(), name);
                assertEquals(block.getDamage(), loaded.getLegacyData(), name);
            }
        }
    }

    @Test
    void keepsTheAxisWhileWaxingAndChangingOxidation() {
        Block.init();
        BlockCopperChain original = (BlockCopperChain) Block.get(BlockID.WEATHERED_COPPER_CHAIN, 2);
        Block next = original.getStateWithOxidizationLevel(OxidizationLevel.EXPOSED);
        assertEquals(Block.get(BlockID.EXPOSED_COPPER_CHAIN, 2).getFullId(), next.getFullId());

        original.level = mock(Level.class);
        when(original.level.setBlock(same(original), any(Block.class))).thenReturn(true);
        assertTrue(original.setWaxed(true));
        ArgumentCaptor<Block> replacement = ArgumentCaptor.forClass(Block.class);
        verify(original.level).setBlock(same(original), replacement.capture());
        assertEquals(Block.get(BlockID.WAXED_WEATHERED_COPPER_CHAIN, 2).getFullId(), replacement.getValue().getFullId());
    }
}
