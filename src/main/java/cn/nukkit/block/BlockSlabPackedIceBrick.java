package cn.nukkit.block;

import cn.nukkit.item.Item;
import cn.nukkit.item.ItemBlock;
import cn.nukkit.item.ItemTool;
import cn.nukkit.utils.BlockColor;

public class BlockSlabPackedIceBrick extends BlockSlab {

    public BlockSlabPackedIceBrick() {
        this(0);
    }

    public BlockSlabPackedIceBrick(int meta) {
        super(meta, PACKED_ICE_BRICK_DOUBLE_SLAB);
    }

    @Override
    public int getId() {
        return PACKED_ICE_BRICK_SLAB;
    }

    @Override
    public String getSlabName() {
        return "Packed Ice Brick";
    }

    @Override
    public double getHardness() {
        return 0.5;
    }

    @Override
    public boolean canHarvestWithHand() {
        return false;
    }

    @Override
    public int getToolType() {
        return ItemTool.TYPE_PICKAXE;
    }

    @Override
    public Item[] getDrops(Item item) {
        return new Item[]{
                this.toItem()
        };
    }

    @Override
    public Item toItem() {
        return new ItemBlock(Block.get(this.getId(), 0), 0);
    }

    @Override
    public boolean hasTopBit() {
        return (this.getDamage() & 0x01) == 1;
    }

    @Override
    public void setTopBit(boolean topBit) {
        this.setDamage(topBit ? 1 : 0);
    }

    @Override
    public BlockColor getColor() {
        return BlockColor.ICE_BLOCK_COLOR;
    }
}
