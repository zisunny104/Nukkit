package cn.nukkit.block;

public class BlockWallCalcitePolishedBrick extends BlockWallIndependentID {

    public BlockWallCalcitePolishedBrick() {
        this(0);
    }

    public BlockWallCalcitePolishedBrick(int meta) {
        super(meta);
    }

    @Override
    public String getName() {
        return "Polished Calcite Brick Wall";
    }

    @Override
    public int getId() {
        return POLISHED_CALCITE_BRICK_WALL;
    }
}
