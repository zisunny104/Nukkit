package cn.nukkit.block;

public class BlockWaxedWeatheredCopperBars extends BlockCopperBarsBase {

    public BlockWaxedWeatheredCopperBars() {
        this(0);
    }

    public BlockWaxedWeatheredCopperBars(int meta) {
        super(meta);
    }

    @Override
    public int getId() {
        return WAXED_WEATHERED_COPPER_BARS;
    }

    @Override
    public String getName() {
        return "Waxed Weathered Copper Bars";
    }
}
