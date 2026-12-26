package cn.nukkit.block;

public class BlockOxidizedCopperBars extends BlockCopperBarsBase {

    public BlockOxidizedCopperBars() {
        this(0);
    }

    public BlockOxidizedCopperBars(int meta) {
        super(meta);
    }

    @Override
    public int getId() {
        return OXIDIZED_COPPER_BARS;
    }

    @Override
    public String getName() {
        return "Oxidized Copper Bars";
    }
}
