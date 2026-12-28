package cn.nukkit.test;

import cn.nukkit.block.Block;
import cn.nukkit.block.BlockID;
import cn.nukkit.block.BlockSlab;
import cn.nukkit.block.BlockStairs;
import cn.nukkit.level.Level;
import static org.mockito.Mockito.mock;
import cn.nukkit.item.Item;
import cn.nukkit.item.RuntimeItems;
import com.google.gson.JsonObject;
import cn.nukkit.level.GlobalBlockPalette;
import cn.nukkit.level.format.leveldb.BlockStateMapping;
import cn.nukkit.utils.DyeColor;
import cn.nukkit.math.BlockFace;
import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

class ColoredBlockIdsTest {
    @Test
    void colorsShareBlockIdsAndKeepTheirVanillaStatesAndItems() {
        Block.init();
        Item.init();
        if (RuntimeItems.getMapping() == null) RuntimeItems.init();
        if (GlobalBlockPalette.getCurrentBlockPalette().getLegacyToRuntimeIdMap().isEmpty()) {
            GlobalBlockPalette.init();
        }
        checkFamilies("concrete", BlockID.CONCRETE_SLAB, BlockID.CONCRETE_DOUBLE_SLAB, BlockID.CONCRETE_STAIRS);
        checkFamilies("wool", BlockID.WOOL_SLAB, BlockID.WOOL_DOUBLE_SLAB, BlockID.WOOL_STAIRS);
    }

    private void checkFamilies(String material, int singleId, int doubleId, int stairsId) {
        var mapping = BlockStateMapping.get();
        BlockSlab red = (BlockSlab) Block.get(BlockID.RED_CONCRETE_SLAB);
        assertTrue(red.canMergeAgainst(Block.get(BlockID.RED_CONCRETE_SLAB, 1), BlockFace.DOWN));
        assertFalse(red.canMergeAgainst(Block.get(BlockID.ORANGE_CONCRETE_SLAB, 1), BlockFace.DOWN));
        for (DyeColor color : DyeColor.values()) {
            String name = color.name().toLowerCase(Locale.ROOT) + "_" + material;
            Item item = Item.fromString("minecraft:" + name + "_slab");
            int data = color.getWoolData() << 1;
            BlockSlab slab = (BlockSlab) item.getBlock();
            assertEquals(singleId, slab.getId(), name);
            assertEquals(data, slab.getDamage(), name);
            item.setDamage(0);
            assertEquals(data, item.getBlock().getDamage(), name);
            int lowerRuntimeId = GlobalBlockPalette.getOrCreateRuntimeId(slab.getId(), data);
            var creative = new JsonObject();
            creative.addProperty("id", "minecraft:" + name + "_slab");
            creative.addProperty("blockRuntimeId", lowerRuntimeId);
            Item creativeItem = RuntimeItems.getMapping().parseCreativeItem(creative, false);
            assertEquals(item.getId(), creativeItem.getId(), name);
            assertEquals(0, creativeItem.getDamage(), name);
            assertEquals(data, creativeItem.getBlock().getDamage(), name);
            assertNotEquals(mapping.getState(slab.getId(), data).getVanillaState().getCompound("states"),
                    mapping.getState(slab.getId(), data | 1).getVanillaState().getCompound("states"), name);
            for (boolean top : new boolean[]{false, true}) {
                slab.setTopBit(top);
                assertEquals(data | (top ? 1 : 0), slab.getDamage(), name);
                var stored = mapping.getState(slab.getId(), slab.getDamage());
                assertEquals("minecraft:" + name + "_slab", stored.getVanillaState().getString("name"));
                assertEquals(slab.getFullId(), GlobalBlockPalette.getLegacyFullId(
                        GlobalBlockPalette.getOrCreateRuntimeId(slab.getId(), slab.getDamage())));
                var loaded = mapping.getState(stored.getRuntimeId());
                assertEquals(slab.getId(), loaded.getLegacyId(), name);
                assertEquals(slab.getDamage(), loaded.getLegacyData(), name);
                assertEquals(item.getId(), slab.toItem().getId(), name);
            }
            Block doubled = Block.get(doubleId, data);
            assertEquals("minecraft:" + name + "_double_slab",
                    mapping.getState(doubled.getId(), doubled.getDamage()).getVanillaState().getString("name"));
            assertEquals(item.getId(), doubled.toItem().getId(), name);

            Item stairItem = Item.fromString("minecraft:" + name + "_stairs");
            BlockStairs stairs = (BlockStairs) stairItem.getBlock();
            int colorBits = color.getWoolData() << 6;
            assertEquals(stairsId, stairs.getId(), name);
            assertEquals(colorBits, stairs.getDamage(), name);
            stairs.level = mock(Level.class);
            assertTrue(stairs.place(stairItem, stairs, Block.get(BlockID.STONE), BlockFace.DOWN, 0.5, 0.5, 0.5, null));
            assertEquals(colorBits | 6, stairs.getDamage(), name);
            assertEquals(stairItem.getId(), stairs.toItem().getId(), name);
            for (int state = 0; state < 8; state++) {
                int stateData = colorBits | state;
                var stored = mapping.getState(stairsId, stateData);
                assertEquals("minecraft:" + name + "_stairs", stored.getVanillaState().getString("name"));
                assertEquals(stateData, mapping.getState(stored.getRuntimeId()).getLegacyData(), name);
            }
        }
    }
}
