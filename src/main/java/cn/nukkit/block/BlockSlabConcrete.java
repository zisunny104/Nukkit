package cn.nukkit.block;

import cn.nukkit.item.Item;
import cn.nukkit.item.ItemBlock;
import cn.nukkit.utils.material.BlockType;

public class BlockSlabConcrete extends BlockSlabWhiteConcrete {
    public BlockSlabConcrete() {
        this(0);
    }

    public BlockSlabConcrete(int meta) {
        super(meta);
    }

    @Override
    public void setTopBit(boolean topBit) {
        this.setDamage((this.getDamage() & ~1) | (topBit ? 1 : 0));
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
        return new ItemBlock(Block.get(this.getId(), color), 0);
    }
}
