package cn.nukkit.block;

import cn.nukkit.Player;
import cn.nukkit.blockentity.BlockEntity;
import cn.nukkit.blockentity.BlockEntityCopperGolemStatue;
import cn.nukkit.item.Item;
import cn.nukkit.item.ItemBlock;
import cn.nukkit.item.ItemTool;
import cn.nukkit.math.BlockFace;
import cn.nukkit.nbt.tag.CompoundTag;
import cn.nukkit.nbt.tag.Tag;
import cn.nukkit.utils.Faceable;

/**
 * A copper golem statue. Data: the facing (south, west, north, east), the pose is kept by the block entity.
 * TODO: turning back into a golem.
 */
public abstract class BlockGolemStatue extends BlockTransparentMeta implements Faceable, CopperFamily {

    private static final int POSE_COUNT = 4;

    protected BlockGolemStatue(int meta) {
        super(meta);
    }

    @Override
    public BlockFace getBlockFace() {
        return BlockFace.fromHorizontalIndex(this.getDamage() & 0x3);
    }

    @Override
    public boolean place(Item item, Block block, Block target, BlockFace face, double fx, double fy, double fz, Player player) {
        int direction = player != null ? player.getDirection().getOpposite().getHorizontalIndex() : 0;
        this.setDamage(direction & 0x3);
        if (!this.getLevel().setBlock(block, this, true, true)) {
            return false;
        }

        CompoundTag nbt = new CompoundTag()
                .putString("id", BlockEntity.COPPER_GOLEM_STATUE)
                .putInt("x", (int) block.x)
                .putInt("y", (int) block.y)
                .putInt("z", (int) block.z);
        if (item.hasCustomBlockData()) {
            for (Tag tag : item.getCustomBlockData().getAllTags()) {
                nbt.put(tag.getName(), tag);
            }
        }
        BlockEntity.createBlockEntity(BlockEntity.COPPER_GOLEM_STATUE, this.getChunk(), nbt);
        return true;
    }

    @Override
    public boolean canBeActivated() {
        return true;
    }

    @Override
    public boolean onActivate(Item item, Player player) {
        return CopperFamily.super.onActivate(item, player) || this.switchPose(item, player);
    }

    /**
     * Switches to the next pose. An axe is left alone, it only scrapes.
     */
    private boolean switchPose(Item item, Player player) {
        if (player == null || item.isAxe()
                || !(this.getLevel().getBlockEntity(this) instanceof BlockEntityCopperGolemStatue statue)) {
            return false;
        }

        statue.namedTag.putInt("Pose", (statue.namedTag.getInt("Pose") + 1) % POSE_COUNT);
        statue.chunk.setChanged();
        statue.spawnToAll();
        this.getLevel().updateComparatorOutputLevel(this);
        return true;
    }

    @Override
    public double getHardness() {
        return 3;
    }

    @Override
    public double getResistance() {
        return 6;
    }

    @Override
    public int getToolType() {
        return ItemTool.TYPE_PICKAXE;
    }

    @Override
    public boolean isSolid() {
        return false;
    }

    @Override
    public Item toItem() {
        return new ItemBlock(Block.get(this.getId(), 0), 0);
    }

    @Override
    public double getMinX() {
        return this.x + 0.1875;
    }

    @Override
    public double getMaxX() {
        return this.x + 0.8125;
    }

    @Override
    public double getMinZ() {
        return this.z + 0.1875;
    }

    @Override
    public double getMaxZ() {
        return this.z + 0.8125;
    }

    @Override
    public double getMaxY() {
        return this.y + 0.875;
    }

    @Override
    public int[] getFamilyIds() {
        return CopperFamilies.GOLEM_STATUE;
    }

    @Override
    public int onUpdate(int type) {
        int result = CopperFamily.super.onUpdate(type);
        return result != 0 ? result : super.onUpdate(type);
    }

    @Override
    public boolean hasComparatorInputOverride() {
        return true;
    }

    /** 1 to 4 by pose. */
    @Override
    public int getComparatorInputOverride() {
        if (this.getLevel().getBlockEntity(this) instanceof BlockEntityCopperGolemStatue statue) {
            return Math.floorMod(statue.namedTag.getInt("Pose"), POSE_COUNT) + 1;
        }
        return 0;
    }
}
