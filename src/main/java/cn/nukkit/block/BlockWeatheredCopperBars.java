package cn.nukkit.block;

public class BlockWeatheredCopperBars extends BlockCopperBarsBase {

    public BlockWeatheredCopperBars() {
        this(0);
    }

    public BlockWeatheredCopperBars(int meta) {
        super(meta);
    }

    @Override
    public int getId() {
        return WEATHERED_COPPER_BARS;
    }

    @Override
    public String getName() {
        return "Weathered Copper Bars";
    }
}
