package cn.nukkit.block;

import cn.nukkit.item.ItemTool;
import cn.nukkit.utils.BlockColor;

public class BlockDoubleSlabCalcite extends BlockDoubleSlabBase {

    public BlockDoubleSlabCalcite() {
        this(0);
    }

    public BlockDoubleSlabCalcite(int meta) {
        super(meta);
    }
    
    @Override
    public int getId() {
        return CALCITE_DOUBLE_SLAB;
    }
    
    @Override
    public int getSingleSlabId() {
        return CALCITE_SLAB;
    }

    @Override
    public int getItemDamage() {
        return 0;
    }

    @Override
    public String getSlabName() {
        return "Calcite";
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
