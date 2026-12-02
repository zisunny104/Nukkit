package cn.nukkit.block;

public class BlockWeatheredCopperLantern extends BlockCopperLanternBase {

    public BlockWeatheredCopperLantern() {
        this(0);
    }

    public BlockWeatheredCopperLantern(int meta) {
        super(meta);
    }

    @Override
    public int getId() {
        return WEATHERED_COPPER_LANTERN;
    }

    @Override
    public String getName() {
        return "Weathered Copper Lantern";
    }
}
