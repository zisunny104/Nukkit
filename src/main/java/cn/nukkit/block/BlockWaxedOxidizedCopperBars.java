package cn.nukkit.block;

public class BlockWaxedOxidizedCopperBars extends BlockCopperBarsBase {

    public BlockWaxedOxidizedCopperBars() {
        this(0);
    }

    public BlockWaxedOxidizedCopperBars(int meta) {
        super(meta);
    }

    @Override
    public int getId() {
        return WAXED_OXIDIZED_COPPER_BARS;
    }

    @Override
    public String getName() {
        return "Waxed Oxidized Copper Bars";
    }
}
