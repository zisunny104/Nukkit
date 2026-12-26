package cn.nukkit.block;

public class BlockWallCalcitePolished extends BlockWallIndependentID {

    public BlockWallCalcitePolished() {
        this(0);
    }

    public BlockWallCalcitePolished(int meta) {
        super(meta);
    }

    @Override
    public String getName() {
        return "Polished Calcite Wall";
    }

    @Override
    public int getId() {
        return POLISHED_CALCITE_WALL;
    }
}
