package cn.nukkit.block;

public class BlockWallCalcite extends BlockWallIndependentID {

    public BlockWallCalcite() {
        this(0);
    }

    public BlockWallCalcite(int meta) {
        super(meta);
    }

    @Override
    public String getName() {
        return "Calcite Wall";
    }

    @Override
    public int getId() {
        return CALCITE_WALL;
    }
}
