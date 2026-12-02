package cn.nukkit.block;

public class BlockCopperLantern extends BlockCopperLanternBase {

    public BlockCopperLantern() {
        this(0);
    }

    public BlockCopperLantern(int meta) {
        super(meta);
    }

    @Override
    public int getId() {
        return COPPER_LANTERN;
    }

    @Override
    public String getName() {
        return "Copper Lantern";
    }
}
