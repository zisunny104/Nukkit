package cn.nukkit.block;

import cn.nukkit.item.Item;
import cn.nukkit.utils.material.BlockType;

public class BlockDoubleSlabWool extends BlockDoubleSlabWhiteWool {
    public BlockDoubleSlabWool() {
        this(0);
    }

    public BlockDoubleSlabWool(int meta) {
        super(meta);
    }

    @Override
    public String getSlabName() {
        return ColoredBlockIds.dye(this.getId(), this.getDamage()).getName() + " Wool";
    }

    @Override
    public BlockType getBlockType() {
        return BlockTypes.getFromLegacy(ColoredBlockIds.originalId(this.getId(), this.getDamage()));
    }

    @Override
    public int getItemId() {
        return 255 - ColoredBlockIds.originalId(this.getId(), this.getDamage());
    }

    @Override
    public Item toItem() {
        int color = ColoredBlockIds.variantData(this.getId(), this.getDamage());
        return Block.get(this.getSingleSlabId(), color).toItem();
    }
}
