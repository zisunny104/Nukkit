package cn.nukkit.block;

import cn.nukkit.item.Item;
import cn.nukkit.utils.BlockColor;

// TODO: official cracking behavior (age 0-3) is not verified, the block only keeps its state
public class BlockBrittleIce extends BlockTransparentMeta {

    public BlockBrittleIce() {
        this(0);
    }

    public BlockBrittleIce(int meta) {
        super(meta);
    }

    @Override
    public int getId() {
        return BRITTLE_ICE;
    }

    @Override
    public String getName() {
        return "Brittle Ice";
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
    public double getFrictionFactor() {
        return 0.98;
    }

    @Override
    public Item toItem() {
        return Item.get(AIR);
    }

    @Override
    public BlockColor getColor() {
        return BlockColor.ICE_BLOCK_COLOR;
    }
}
