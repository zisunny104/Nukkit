package cn.nukkit.block;

public class BlockWallSnowBrick extends BlockWallIndependentID {

    public BlockWallSnowBrick() {
        this(0);
    }

    public BlockWallSnowBrick(int meta) {
        super(meta);
    }

    @Override
    public String getName() {
        return "Snow Brick Wall";
    }

    @Override
    public int getId() {
        return SNOW_BRICK_WALL;
    }
}
