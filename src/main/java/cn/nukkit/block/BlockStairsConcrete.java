package cn.nukkit.block;

import cn.nukkit.item.Item;
import cn.nukkit.item.ItemBlock;
import cn.nukkit.utils.material.BlockType;

public class BlockStairsConcrete extends BlockStairsWhiteConcrete {
    public BlockStairsConcrete() {
        this(0);
    }

    public BlockStairsConcrete(int meta) {
        super(meta);
    }

    @Override
    public String getName() {
        return ColoredBlockIds.dye(this.getId(), this.getDamage()).getName() + " Concrete Stairs";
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
