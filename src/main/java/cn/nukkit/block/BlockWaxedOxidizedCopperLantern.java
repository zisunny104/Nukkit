package cn.nukkit.block;

public class BlockWaxedOxidizedCopperLantern extends BlockCopperLanternBase {

    public BlockWaxedOxidizedCopperLantern() {
        this(0);
    }

    public BlockWaxedOxidizedCopperLantern(int meta) {
        super(meta);
    }

    @Override
    public int getId() {
        return WAXED_OXIDIZED_COPPER_LANTERN;
    }

    @Override
    public String getName() {
        return "Waxed Oxidized Copper Lantern";
    }
}
