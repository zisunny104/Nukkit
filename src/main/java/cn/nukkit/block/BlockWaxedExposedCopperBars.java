package cn.nukkit.block;

public class BlockWaxedExposedCopperBars extends BlockCopperBarsBase {

    public BlockWaxedExposedCopperBars() {
        this(0);
    }

    public BlockWaxedExposedCopperBars(int meta) {
        super(meta);
    }

    @Override
    public int getId() {
        return WAXED_EXPOSED_COPPER_BARS;
    }

    @Override
    public String getName() {
        return "Waxed Exposed Copper Bars";
    }
}
