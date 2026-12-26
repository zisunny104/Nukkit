package cn.nukkit.block;

public class BlockWaxedWeatheredCopperLantern extends BlockCopperLanternBase {

    public BlockWaxedWeatheredCopperLantern() {
        this(0);
    }

    public BlockWaxedWeatheredCopperLantern(int meta) {
        super(meta);
    }

    @Override
    public int getId() {
        return WAXED_WEATHERED_COPPER_LANTERN;
    }

    @Override
    public String getName() {
        return "Waxed Weathered Copper Lantern";
    }
}
