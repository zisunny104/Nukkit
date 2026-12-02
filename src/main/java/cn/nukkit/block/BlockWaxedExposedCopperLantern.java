package cn.nukkit.block;

public class BlockWaxedExposedCopperLantern extends BlockCopperLanternBase {

    public BlockWaxedExposedCopperLantern() {
        this(0);
    }

    public BlockWaxedExposedCopperLantern(int meta) {
        super(meta);
    }

    @Override
    public int getId() {
        return WAXED_EXPOSED_COPPER_LANTERN;
    }

    @Override
    public String getName() {
        return "Waxed Exposed Copper Lantern";
    }
}
