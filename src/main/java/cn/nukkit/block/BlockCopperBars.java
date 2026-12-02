package cn.nukkit.block;

public class BlockCopperBars extends BlockCopperBarsBase {

    public BlockCopperBars() {
        this(0);
    }

    public BlockCopperBars(int meta) {
        super(meta);
    }

    @Override
    public int getId() {
        return COPPER_BARS;
    }

    @Override
    public String getName() {
        return "Copper Bars";
    }
}
