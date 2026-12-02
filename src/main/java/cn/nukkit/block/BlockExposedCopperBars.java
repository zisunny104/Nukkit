package cn.nukkit.block;

public class BlockExposedCopperBars extends BlockCopperBarsBase {

    public BlockExposedCopperBars() {
        this(0);
    }

    public BlockExposedCopperBars(int meta) {
        super(meta);
    }

    @Override
    public int getId() {
        return EXPOSED_COPPER_BARS;
    }

    @Override
    public String getName() {
        return "Exposed Copper Bars";
    }
}
