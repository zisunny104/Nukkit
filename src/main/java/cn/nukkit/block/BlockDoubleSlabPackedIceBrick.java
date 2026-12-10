package cn.nukkit.block;

import cn.nukkit.item.ItemTool;
import cn.nukkit.utils.BlockColor;

public class BlockDoubleSlabPackedIceBrick extends BlockDoubleSlabBase {

    public BlockDoubleSlabPackedIceBrick() {
        this(0);
    }

    public BlockDoubleSlabPackedIceBrick(int meta) {
        super(meta);
    }
    
    @Override
    public int getId() {
        return PACKED_ICE_BRICK_DOUBLE_SLAB;
    }
    
    @Override
    public int getSingleSlabId() {
        return PACKED_ICE_BRICK_SLAB;
    }

    @Override
    public int getItemDamage() {
        return 0;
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
    public double getResistance() {
        return 0.5;
    }
    
    @Override
    public boolean canHarvestWithHand() {
        return false;
    }
    
    @Override
    public int getToolTier() {
        return ItemTool.TIER_WOODEN;
    }
    
    @Override
    public int getToolType() {
        return ItemTool.TYPE_PICKAXE;
    }
    
    @Override
    public BlockColor getColor() {
        return BlockColor.ICE_BLOCK_COLOR;
    }
}
