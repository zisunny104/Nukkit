package cn.nukkit.block;

public class BlockExposedCopperLantern extends BlockCopperLanternBase {

    public BlockExposedCopperLantern() {
        this(0);
    }

    public BlockExposedCopperLantern(int meta) {
        super(meta);
    }

    @Override
    public int getId() {
        return EXPOSED_COPPER_LANTERN;
    }

    @Override
    public String getName() {
        return "Exposed Copper Lantern";
    }
}
