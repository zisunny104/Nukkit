package cn.nukkit.block;

public class BlockWallPackedIceBrick extends BlockWallIndependentID {

    public BlockWallPackedIceBrick() {
        this(0);
    }

    public BlockWallPackedIceBrick(int meta) {
        super(meta);
    }

    @Override
    public String getName() {
        return "Packed Ice Brick Wall";
    }

    @Override
    public int getId() {
        return PACKED_ICE_BRICK_WALL;
    }
}
