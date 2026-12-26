package cn.nukkit.block;

import cn.nukkit.item.ItemTool;
import cn.nukkit.utils.BlockColor;

public class BlockStairsCalcitePolishedBrick extends BlockStairs {

    public BlockStairsCalcitePolishedBrick() {
        this(0);
    }

    public BlockStairsCalcitePolishedBrick(int meta) {
        super(meta);
    }
    
    @Override
    public int getId() {
        return POLISHED_CALCITE_BRICK_STAIRS;
    }
    
    @Override
    public String getName() {
        return "Polished Calcite Brick Stairs";
    }
    
    @Override
    public double getHardness() {
        return 0.75;
    }
    
    @Override
    public double getResistance() {
        return 0.75;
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
        return BlockColor.QUARTZ_BLOCK_COLOR;
    }
}
