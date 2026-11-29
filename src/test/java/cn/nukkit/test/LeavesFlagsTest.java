package cn.nukkit.test;

import cn.nukkit.block.*;
import cn.nukkit.item.Item;
import cn.nukkit.level.GlobalBlockPalette;
import cn.nukkit.level.Level;
import cn.nukkit.level.format.leveldb.BlockStateMapping;
import cn.nukkit.math.BlockFace;
import cn.nukkit.nbt.tag.CompoundTag;
import cn.nukkit.nbt.tag.ListTag;
import cn.nukkit.utils.Utils;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import java.util.HashSet;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LeavesFlagsTest {
    @Test
    void poplarColorsShareOneIdAndPreserveTheirVanillaStatesAndItems() {
        Block.init();
        Item.init();
        if (GlobalBlockPalette.getCurrentBlockPalette().getLegacyToRuntimeIdMap().isEmpty()) {
            GlobalBlockPalette.init();
        }

        int[] legacyIds = {BlockID.YELLOW_POPLAR_LEAVES, BlockID.ORANGE_POPLAR_LEAVES, BlockID.RED_POPLAR_LEAVES};
        var mapping = BlockStateMapping.get();
        for (var color : BlockPoplarLeaves.Color.values()) {
            int legacyId = legacyIds[color.ordinal()];
            String name = "minecraft:" + color.name().toLowerCase(Locale.ROOT) + "_poplar_leaves";
            for (int flags = 0; flags < 4; flags++) {
                BlockPoplarLeaves leaves = (BlockPoplarLeaves) Block.get(legacyId, flags);
                assertEquals(BlockID.POPLAR_LEAVES, leaves.getId(), name);
                assertEquals(color.data() | flags, leaves.getDamage(), name);
                assertEquals(color, leaves.getLeafColor(), name);
                assertEquals((flags & 1) != 0, leaves.isCheckDecay(), name);
                assertEquals((flags & 2) != 0, leaves.isPersistent(), name);
                var stored = mapping.getState(leaves.getId(), leaves.getDamage());
                assertEquals(name, stored.getVanillaState().getString("name"));
                var loaded = mapping.getState(stored.getRuntimeId());
                assertEquals(BlockID.POPLAR_LEAVES, loaded.getLegacyId(), name);
                assertEquals(leaves.getDamage(), loaded.getLegacyData(), name);
                Item item = leaves.toItem();
                assertEquals(255 - legacyId, item.getId(), name);
                assertEquals(0, item.getDamage(), name);
                item.setDamage(0);
                assertEquals(color.data(), item.getBlock().getDamage(), name);
            }
        }
    }

    @Test @SuppressWarnings("unchecked")
    void flagsSurvivePaletteStorageAndPlacementForEveryLeafKind() {
        Block.init();
        if (GlobalBlockPalette.getCurrentBlockPalette().getLegacyToRuntimeIdMap().isEmpty()) {
            GlobalBlockPalette.init();
        }
        var states = (ListTag<CompoundTag>) Utils.loadTagResource("runtime_block_states.dat");
        int checked = 0;
        var species = new HashSet<String>();
        for (var state : states.getAll()) {
            int id = state.getInt("id"), data = state.getShort("data");
            Block block = Block.get(id, data);
            if (!(block instanceof BlockLeaves leaves)) continue;
            var flags = state.getCompound("states");
            if (!flags.contains("persistent_bit") || !flags.contains("update_bit")) continue;
            String label = state.getString("name") + ":" + data;
            assertEquals(flags.getBoolean("persistent_bit"), leaves.isPersistent(), label);
            assertEquals(flags.getBoolean("update_bit"), leaves.isCheckDecay(), label);
            var saved = BlockStateMapping.get().getState(id, data);
            var stored = saved.getVanillaState().getCompound("states");
            assertEquals(leaves.isPersistent(), stored.getBoolean("persistent_bit"), label);
            assertEquals(leaves.isCheckDecay(), stored.getBoolean("update_bit"), label);
            BlockLeaves loaded = (BlockLeaves) Block.get(saved.getLegacyId(), saved.getLegacyData());
            assertEquals(leaves.isPersistent(), loaded.isPersistent(), label);
            assertEquals(leaves.isCheckDecay(), loaded.isCheckDecay(), label);
            leaves.setPersistent(false);
            leaves.setCheckDecay(true);
            leaves.level = mock(Level.class);
            assertTrue(leaves.place(Item.get(Item.AIR), leaves, new BlockStone(), BlockFace.UP, 0.5, 1, 0.5, null));
            assertTrue(leaves.isPersistent(), label);
            assertEquals(0, leaves.onUpdate(Level.BLOCK_UPDATE_RANDOM), label);
            checked++;
            species.add(state.getString("name"));
        }
        assertTrue(checked >= 66);
        assertTrue(species.size() >= 14);
    }
}
