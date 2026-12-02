package cn.nukkit.block;

public class BlockWaxedCopperLantern extends BlockCopperLanternBase {

    public BlockWaxedCopperLantern() {
        this(0);
    }

    public BlockWaxedCopperLantern(int meta) {
        super(meta);
    }

    @Override
    public int getId() {
        return WAXED_COPPER_LANTERN;
    }

    @Override
    public String getName() {
        return "Waxed Copper Lantern";
    }
}
