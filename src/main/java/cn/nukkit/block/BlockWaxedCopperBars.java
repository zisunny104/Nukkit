package cn.nukkit.block;

public class BlockWaxedCopperBars extends BlockCopperBarsBase {

    public BlockWaxedCopperBars() {
        this(0);
    }

    public BlockWaxedCopperBars(int meta) {
        super(meta);
    }

    @Override
    public int getId() {
        return WAXED_COPPER_BARS;
    }

    @Override
    public String getName() {
        return "Waxed Copper Bars";
    }
}
