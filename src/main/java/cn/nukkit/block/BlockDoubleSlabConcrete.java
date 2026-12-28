package cn.nukkit.block;

import cn.nukkit.item.Item;
import cn.nukkit.utils.material.BlockType;

public class BlockDoubleSlabConcrete extends BlockDoubleSlabWhiteConcrete {
    public BlockDoubleSlabConcrete() {
        this(0);
    }

    public BlockDoubleSlabConcrete(int meta) {
        super(meta);
    }

    @Override
    public String getSlabName() {
        return ColoredBlockIds.dye(this.getId(), this.getDamage()).getName() + " Concrete";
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
