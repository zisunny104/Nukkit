package cn.nukkit.block;

import cn.nukkit.item.ItemTool;
import cn.nukkit.utils.BlockColor;

public class BlockStairsPackedIceBrick extends BlockStairs {

    public BlockStairsPackedIceBrick() {
        this(0);
    }

    public BlockStairsPackedIceBrick(int meta) {
        super(meta);
    }
    
    @Override
    public int getId() {
        return PACKED_ICE_BRICK_STAIRS;
    }
    
    @Override
    public String getName() {
        return "Packed Ice Brick Stairs";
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
