package cn.nukkit.block;

public class BlockOxidizedCopperLantern extends BlockCopperLanternBase {

    public BlockOxidizedCopperLantern() {
        this(0);
    }

    public BlockOxidizedCopperLantern(int meta) {
        super(meta);
    }

    @Override
    public int getId() {
        return OXIDIZED_COPPER_LANTERN;
    }

    @Override
    public String getName() {
        return "Oxidized Copper Lantern";
    }
}
