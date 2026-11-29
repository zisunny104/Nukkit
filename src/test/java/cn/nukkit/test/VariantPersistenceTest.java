package cn.nukkit.test;

import cn.nukkit.block.Block;
import cn.nukkit.block.BlockID;
import cn.nukkit.block.CopperFamily;
import cn.nukkit.blockentity.BlockEntityChest;
import cn.nukkit.blockentity.BlockEntityCopperGolemStatue;
import cn.nukkit.blockentity.BlockEntitySpawnable;
import cn.nukkit.item.Item;
import cn.nukkit.item.RuntimeItems;
import cn.nukkit.level.Level;
import cn.nukkit.nbt.NBTIO;
import cn.nukkit.nbt.tag.CompoundTag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class VariantPersistenceTest {
    @Test
    void oldNumericAndNamedItemTagsRetainVariantsAndContents() {
        Item.init();
        if (RuntimeItems.getMapping() == null) RuntimeItems.init();

        for (String variant : new String[]{"red_concrete_slab", "cyan_wool_stairs", "orange_poplar_leaves",
                "waxed_weathered_copper_chain"}) {
            String identifier = "minecraft:" + variant;
            Item source = Item.fromString(identifier);
            source.setCount(3);
            source.setCustomName("Preserved item");
            CompoundTag numeric = NBTIO.putItemHelper(source, 7);
            CompoundTag named = NBTIO.putNetworkItemHelper(source);
            assertEquals(7, numeric.getByte("Slot"));
            assertEquals(identifier, named.getString("Name"));
            for (CompoundTag tag : new CompoundTag[]{numeric, named}) {
                Item loaded = NBTIO.getItemHelper(tag);
                assertEquals(source.getId(), loaded.getId(), variant);
                assertEquals(source.getBlock().getFullId(), loaded.getBlock().getFullId(), variant);
                assertEquals(3, loaded.getCount(), variant);
                assertEquals("Preserved item", loaded.getCustomName(), variant);
            }
        }
    }

    @Test
    void copperContainersAndStatuesSendBlockBeforeExistingBlockEntity() {
        Block.init();
        checkBlockEntity(Block.get(BlockID.COPPER_CHEST), mock(BlockEntityChest.class));
        checkBlockEntity(Block.get(BlockID.COPPER_GOLEM_STATUE), mock(BlockEntityCopperGolemStatue.class));
    }

    private void checkBlockEntity(Block block, BlockEntitySpawnable blockEntity) {
        Level level = mock(Level.class);
        block.level = level;
        when(level.getBlockEntity(block)).thenReturn(blockEntity);
        when(level.setBlock(same(block), any(Block.class), eq(true))).thenReturn(true);
        assertTrue(((CopperFamily) block).setWaxed(true));

        var calls = inOrder(level, blockEntity);
        calls.verify(level).setBlock(same(block), any(Block.class), eq(true));
        calls.verify(blockEntity).spawnToAll();
    }
}
