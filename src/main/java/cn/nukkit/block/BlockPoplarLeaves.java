package cn.nukkit.block;

import cn.nukkit.item.Item;
import cn.nukkit.item.ItemBlock;
import cn.nukkit.math.NukkitRandom;
import cn.nukkit.utils.material.BlockType;

public class BlockPoplarLeaves extends BlockYellowPoplarLeaves {

    static final int STATE_BITS = 2;

    public enum Color {
        YELLOW("Yellow"),
        ORANGE("Orange"),
        RED("Red");

        private static final Color[] COLORS = values();
        private final String displayName;

        Color(String displayName) {
            this.displayName = displayName;
        }

        public int data() {
            return this.ordinal() << STATE_BITS;
        }

        public static Color random(NukkitRandom random) {
            return COLORS[random.nextBoundedInt(COLORS.length)];
        }
    }

    public BlockPoplarLeaves() {
        this(0);
    }

    public BlockPoplarLeaves(int meta) {
        super(meta);
    }

    @Override
    public int getId() {
        return POPLAR_LEAVES;
    }

    public Color getLeafColor() {
        int index = (this.getDamage() >> STATE_BITS) & 3;
        return index < Color.COLORS.length ? Color.COLORS[index] : Color.YELLOW;
    }

    @Override
    public String getName() {
        return this.getLeafColor().displayName + " Poplar Leaves";
    }

    @Override
    public BlockType getBlockType() {
        return BlockTypes.getFromLegacy(ColoredBlockIds.originalId(this.getId(), this.getLeafColor().data()));
    }

    @Override
    public int getItemId() {
        return 255 - ColoredBlockIds.originalId(this.getId(), this.getLeafColor().data());
    }

    @Override
    public Item toItem() {
        return new ItemBlock(Block.get(this.getId(), this.getLeafColor().data()), 0);
    }
}
