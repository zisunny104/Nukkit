package cn.nukkit.block;

import cn.nukkit.Player;
import cn.nukkit.blockentity.BlockEntity;
import cn.nukkit.blockentity.BlockEntityPistonArm;
import cn.nukkit.blockentity.BlockEntitySpawnable;
import cn.nukkit.blockentity.PersistentDataContainerBlockEntity;
import cn.nukkit.event.block.BlockPistonChangeEvent;
import cn.nukkit.event.block.BlockPistonEvent;
import cn.nukkit.event.redstone.RedstoneUpdateEvent;
import cn.nukkit.item.Item;
import cn.nukkit.item.ItemBlock;
import cn.nukkit.level.Level;
import cn.nukkit.math.BlockFace;
import cn.nukkit.math.Vector3;
import cn.nukkit.nbt.tag.CompoundTag;
import cn.nukkit.network.protocol.LevelSoundEventPacket;
import cn.nukkit.utils.Faceable;

import java.util.ArrayList;
import java.util.List;

/**
 * @author CreeperFace
 */
public abstract class BlockPistonBase extends BlockSolidMeta implements Faceable {

    /**
     * Game ticks between a change of power and the piston starting to move
     */
    private static final int START_DELAY = 2;

    /**
     * Game ticks a started movement takes until the blocks arrive
     */
    private static final int TRAVEL_TIME = 2;

    public boolean sticky;

    public BlockPistonBase() {
        this(0);
    }

    public BlockPistonBase(int meta) {
        super(meta);
    }

    public abstract int getPistonHeadBlockId();

    @Override
    public double getResistance() {
        return 1.5;
    }

    @Override
    public double getHardness() {
        return 0.5; // 1.5
    }

    @Override
    public boolean place(Item item, Block block, Block target, BlockFace face, double fx, double fy, double fz, Player player) {
        if (Math.abs(player.getFloorX() - this.x) < 2 && Math.abs(player.getFloorZ() - this.z) < 2) {
            double y = player.y + player.getEyeHeight();
            if (y - this.y > 2) {
                this.setDamage(BlockFace.UP.getIndex());
            } else if (this.y - y > 0) {
                this.setDamage(BlockFace.DOWN.getIndex());
            } else {
                this.setDamage(player.getHorizontalFacing().getIndex());
            }
        } else {
            this.setDamage(player.getHorizontalFacing().getIndex());
        }
        this.getLevel().setBlock(this, this, true, true);

        BlockEntityPistonArm be = (BlockEntityPistonArm) BlockEntity.createBlockEntity(BlockEntity.PISTON_ARM, this.getChunk(), new CompoundTag("")
                .putString("id", BlockEntity.PISTON_ARM)
                .putInt("x", (int) this.x)
                .putInt("y", (int) this.y)
                .putInt("z", (int) this.z)
                .putBoolean("Sticky", this.sticky));
        be.spawnToAll();

        this.scheduleMove();
        return true;
    }

    @Override
    public boolean onBreak(Item item) {
        this.level.setBlock(this, Block.get(BlockID.AIR), true, true);

        Block block = this.getSide(getFacing());
        if (block instanceof BlockPistonHead && ((BlockPistonHead) block).getBlockFace() == this.getFacing()) {
            block.onBreak(item);
        }
        return true;
    }

    public boolean isExtended() {
        BlockFace face = getFacing();
        Block block = getSide(face);
        return block instanceof BlockPistonHead && ((BlockPistonHead) block).getBlockFace() == face;
    }

    @Override
    public int onUpdate(int type) {
        if (type == Level.BLOCK_UPDATE_SCHEDULED) {
            this.checkState();
            return type;
        } else if (type != Level.BLOCK_UPDATE_REDSTONE && type != Level.BLOCK_UPDATE_NORMAL) {
            return 0;
        } else {
            if (type == Level.BLOCK_UPDATE_REDSTONE) {
                RedstoneUpdateEvent ev = new RedstoneUpdateEvent(this);
                getLevel().getServer().getPluginManager().callEvent(ev);
                if (ev.isCancelled()) {
                    return 0;
                }
            }
            this.scheduleMove();
            return type;
        }
    }

    /**
     * Move after the start delay if the power asks for it. Moving right here is not an option: the update may come from
     * the middle of a power calculation, and a piston that moves a part of its own power line would call itself forever.
     */
    private void scheduleMove() {
        BlockEntityPistonArm arm = this.getArm();
        if (arm != null && arm.arrivesAt > this.level.getCurrentTick()) {
            return; // under way, the power is looked at again when it arrives
        }
        if (this.isPowered() != this.isExtended()) {
            this.level.scheduleUpdate(this, START_DELAY);
        }
    }

    private BlockEntityPistonArm getArm() {
        BlockEntity blockEntity = this.level.getBlockEntity(this);
        return blockEntity instanceof BlockEntityPistonArm ? (BlockEntityPistonArm) blockEntity : null;
    }

    /**
     * The start delay or the travel time is over. After the start delay the power decides whether a movement begins,
     * and a begun movement is carried out after the travel time, also when the power has changed meanwhile.
     * <p>
     * The blocks stay where they are until they arrive, so nothing is lost if the server stops on the way.
     */
    private void checkState() {
        // Don't create new piston head from the update it created when broken
        if (this.level.getBlockIdAt((int) this.x, (int) this.y, (int) this.z) != this.getId()) {
            return;
        }

        BlockEntityPistonArm arm = this.getArm();
        if (arm == null) {
            this.move(this.isPowered());
        } else if (arm.arrivesAt == 0) {
            boolean isPowered = this.isPowered();
            if (isPowered != this.isExtended()) {
                arm.arrivesAt = this.level.getCurrentTick() + TRAVEL_TIME;
                arm.arrivingExtended = isPowered;
                this.level.scheduleUpdate(this, TRAVEL_TIME);
            }
        } else if (arm.arrivesAt <= this.level.getCurrentTick()) {
            arm.arrivesAt = 0;
            boolean before = this.isExtended();
            this.move(arm.arrivingExtended);
            // A blocked piston waits for the next update instead of trying again and again
            if (this.isExtended() != before) {
                this.scheduleMove();
            }
        }
    }

    /**
     * Extend or retract now, if the piston is not in that state already.
     */
    private void move(boolean isPowered) {
        BlockFace facing = getFacing();
        boolean extended = isExtended();

        if (isPowered && !extended) {
            BlocksCalculator calculator = new BlocksCalculator(this, facing, true);
            if (calculator.canMove()) {
                if (!this.doMove(true, calculator)) {
                    return;
                }
                this.updateBlockEntity(true);
                this.getLevel().addLevelSoundEvent(this, LevelSoundEventPacket.SOUND_PISTON_OUT);
            }
            return;
        }

        if (!isPowered && extended) {
            if (this.sticky) {
                Vector3 pos = this.add(facing.getXOffset() << 1, facing.getYOffset() << 1, facing.getZOffset() << 1);
                Block block = this.level.getBlock(pos);

                if (block.getId() == AIR) {
                    this.level.setBlock(this.getSideVec(facing), Block.get(BlockID.AIR), true, true);
                }
                boolean pulled = block.canBePulled() && canPush(block, facing.getOpposite(), false) && (!(block instanceof BlockFlowable || block.breakWhenPushed()) || block.getId() == PISTON || block.getId() == STICKY_PISTON)
                        && this.doMove(false, null);
                if (!pulled) {
                    // The head goes back also when nothing can be pulled or a plugin cancelled the pull
                    int headId = this.level.getBlockIdAt((int) this.getSideVec(facing).x, (int) this.getSideVec(facing).y, (int) this.getSideVec(facing).z);
                    if (headId == PISTON_HEAD || headId == PISTON_HEAD_STICKY) {
                        this.level.setBlock(this.getSideVec(facing), Block.get(BlockID.AIR), true, true);
                    } else {
                        this.level.updateAround(this.getSideVec(facing));
                    }
                }
                this.updateBlockEntity(false);
            } else {
                this.updateBlockEntity(false);
                this.level.setBlock(getSideVec(facing), Block.get(BlockID.AIR), true, true);
            }

            this.getLevel().addLevelSoundEvent(this, LevelSoundEventPacket.SOUND_PISTON_IN);
        }
    }

    public BlockFace getFacing() {
        BlockFace face = BlockFace.fromIndex(this.getDamage()).getOpposite();
        if (face == BlockFace.UP) return BlockFace.DOWN;
        if (face == BlockFace.DOWN) return BlockFace.UP;
        return face;
    }

    private boolean isPowered() {
        // the face the head points to does not power the piston
        BlockFace face = getFacing();

        for (BlockFace side : BlockFace.values()) {
            if (side != face && this.level.isSidePowered(this.getSideVec(side), side)) {
                return true;
            }
        }

        return false;
    }

    private void updateBlockEntity(boolean extending) {
        BlockEntity blockEntity = this.level.getBlockEntity(this);
        if (blockEntity instanceof BlockEntityPistonArm) {
            BlockEntityPistonArm arm = (BlockEntityPistonArm) blockEntity;
            if (arm.isExtended() != extending) {
                this.level.getServer().getPluginManager().callEvent(new BlockPistonChangeEvent(this, extending ? 0 : 15, extending ? 15 : 0));
                arm.setExtended(extending);
                this.level.updateObservers(this);
                arm.broadcastMove();
                if (arm.chunk != null) {
                    arm.chunk.setChanged();
                }
            }
        }
    }

    private boolean doMove(boolean extending, BlocksCalculator calculator) {
        BlockFace direction = getFacing();

        if (!extending) {
            this.level.setBlock(this.getSideVec(direction), Block.get(BlockID.AIR), true, true);
        }
        if (calculator == null) {
            calculator = new BlocksCalculator(this, direction, extending);
        }

        if (calculator.canMove()) {
            BlockPistonEvent event = new BlockPistonEvent(this, direction, calculator.getBlocksToMove(), calculator.getBlocksToDestroy(), extending);
            this.level.getServer().getPluginManager().callEvent(event);

            if (event.isCancelled()) {
                return false;
            }

            List<Block> blocks = calculator.getBlocksToMove();
            if (!extending && blocks.isEmpty()) {
                this.level.setBlock(this.getSideVec(direction), Block.get(BlockID.AIR), false, true);
                return true;
            }

            Block pistonHead = null;
            if (extending) {
                pistonHead = this.getSide(direction);
                if (!pistonHead.canBePushed()) {
                    return false; // TODO: figure out why this happens
                }
            }

            List<Block> destroyBlocks = calculator.getBlocksToDestroy();
            for (int i = destroyBlocks.size() - 1; i >= 0; --i) {
                this.level.useBreakOn(destroyBlocks.get(i));
            }

            this.moveBlocks(blocks, extending ? direction : direction.getOpposite(), pistonHead);
            return true;
        } else {
            return false;
        }
    }

    /**
     * Take all blocks away first, then set them at their new places and update them only when everything is in place.
     * No block sees a half finished move that way.
     *
     * @param blocks     blocks to move, in the order the calculator found them
     * @param side       direction the blocks move in
     * @param pistonHead where to put the head, or null when the piston retracts
     */
    private void moveBlocks(List<Block> blocks, BlockFace side, Block pistonHead) {
        List<Block> moved = new ArrayList<>(blocks.size());
        List<CompoundTag> blockEntities = new ArrayList<>(blocks.size()); // null where there is none
        for (Block block : blocks) {
            BlockEntity blockEntity = getBlockEntityToMove(block);
            CompoundTag data = blockEntity == null ? null : blockEntity.closeForMove();

            // Breaking the blocks in the way or closing the block entity may have changed it
            block = this.level.getBlock(block);
            if (block.getId() == AIR) {
                continue;
            }

            this.level.setBlock(block, Block.get(BlockID.AIR), true, false);
            moved.add(block);
            blockEntities.add(data);
        }

        List<Block> placed = new ArrayList<>(moved.size());
        for (int i = 0; i < moved.size(); i++) {
            Block block = moved.get(i);
            CompoundTag data = blockEntities.get(i);
            Block newBlock = block.clone();
            this.level.setBlock(block.getSideVec(side), newBlock, true, false);
            placed.add(newBlock);

            if (newBlock instanceof BlockPistonBase) {
                BlockEntityPistonArm be = (BlockEntityPistonArm) BlockEntity.createBlockEntity(BlockEntity.PISTON_ARM, newBlock.getChunk(), new CompoundTag("")
                        .putString("id", BlockEntity.PISTON_ARM)
                        .putInt("x", (int) newBlock.x)
                        .putInt("y", (int) newBlock.y)
                        .putInt("z", (int) newBlock.z)
                        .putBoolean("Sticky", newBlock.getId() == STICKY_PISTON));
                be.spawnToAll();
            } else if (data != null) {
                data.putInt("x", (int) newBlock.x).putInt("y", (int) newBlock.y).putInt("z", (int) newBlock.z);
                BlockEntity blockEntity = BlockEntity.createBlockEntity(data.getString("id"), newBlock.getChunk(), data);
                if (blockEntity instanceof BlockEntitySpawnable) {
                    ((BlockEntitySpawnable) blockEntity).spawnToAll();
                }
            }
        }

        if (pistonHead != null) {
            this.level.setBlock(pistonHead, Block.get(this.getPistonHeadBlockId(), this.getDamage()), true, true);
        }

        for (Block block : moved) {
            Block left = this.level.getBlock(block);
            if (left.getId() == AIR) {
                this.level.updateChangedBlock(block, left);
            }
        }
        for (Block block : placed) {
            int previous = moved.indexOf(block); // positions are compared
            this.level.updateChangedBlock(previous < 0 ? Block.get(AIR) : moved.get(previous), block);
        }

        // Power that moved along, and power that went through the moved blocks
        for (Block block : moved) {
            if (block.isPowerSource() || block.isNormalBlock()) {
                this.level.updateAroundRedstone(block, null);
                if (block instanceof BlockObserver && ((BlockObserver) block).isPowered()) {
                    this.level.updateAroundRedstone(block.getSideVec(((BlockObserver) block).getBlockFace().getOpposite()), null);
                }
            }
        }
        for (Block block : placed) {
            if (this.level.getBlockIdAt((int) block.x, (int) block.y, (int) block.z) == block.getId()) {
                if (block.isPowerSource() || block.isNormalBlock()) {
                    this.level.updateAroundRedstone(block, null);
                }
                this.level.getBlock(block).onMovedByPiston();
            }
        }
    }

    /**
     * The block entity a piston has to move together with a block. Pistons get a new one, and data that plugins keep for
     * blocks without a block entity belongs to the position.
     */
    private static BlockEntity getBlockEntityToMove(Block block) {
        if (block instanceof BlockPistonBase) {
            return null;
        }
        BlockEntity blockEntity = block.getLevel().getBlockEntity(block);
        return blockEntity instanceof PersistentDataContainerBlockEntity ? null : blockEntity;
    }

    public static boolean canPush(Block block, BlockFace face, boolean destroyBlocks) {
        if (block.canBePushed() && block.getY() >= block.getLevel().getMinBlockY() && (face != BlockFace.DOWN || block.getY() != block.getLevel().getMinBlockY()) && block.getY() <= block.getLevel().getMaxBlockY() && (face != BlockFace.UP || block.getY() != block.getLevel().getMaxBlockY())) {
            if (!(block instanceof BlockPistonBase)) {
                if ((block instanceof BlockFlowable && !(block instanceof BlockEndPortal || block instanceof BlockNetherPortal)) || block.breakWhenPushed()) {
                    return destroyBlocks;
                }
            } else return !((BlockPistonBase) block).isExtended();
            BlockEntity blockEntity = getBlockEntityToMove(block);
            return blockEntity == null || blockEntity.canBeMovedByPiston();
        }
        return false;
    }

    public static class BlocksCalculator {
        private final Vector3 pistonPos;
        private final Block blockToMove;
        private final BlockFace moveDirection;

        private final List<Block> toMove = new ArrayList<>();
        private final List<Block> toDestroy = new ArrayList<>();

        protected Boolean canMove;

        public BlocksCalculator(Block pos, BlockFace facing, boolean extending) {
            this.pistonPos = pos.getLocation();

            if (extending) {
                this.moveDirection = facing;
                this.blockToMove = pos.getSide(facing);
            } else {
                this.moveDirection = facing.getOpposite();
                this.blockToMove = pos.getSide(facing, 2);
            }
        }

        public boolean canMove() {
            return this.canMove == null ? this.canMove = this.eval() : this.canMove;
        }

        private boolean eval() {
            this.toMove.clear();
            this.toDestroy.clear();

            if (!canPush(this.blockToMove, this.moveDirection, false)) {
                if ((this.blockToMove instanceof BlockFlowable && !(this.blockToMove instanceof BlockEndPortal || this.blockToMove instanceof BlockNetherPortal)) || this.blockToMove.breakWhenPushed()) {
                    boolean exists = false;
                    for (Block b : this.toDestroy) {
                        if (b.x == this.blockToMove.x && b.y == this.blockToMove.y && b.z == this.blockToMove.z) {
                            exists = true;
                            break;
                        }
                    }
                    if (!exists) {
                        this.toDestroy.add(this.blockToMove);
                    }
                    return true;
                } else {
                    return false;
                }
            } else if (!this.addBlockLine(this.blockToMove)) {
                return false;
            } else {
                // The list grows while it is checked: a dragged slime block drags what is around it too
                for (int i = 0; i < this.toMove.size(); ++i) {
                    Block b = this.toMove.get(i);
                    if (isSticky(b) && !this.addBranchingBlocks(b)) {
                        return false;
                    }
                }

                return true;
            }
        }

        private boolean addBlockLine(Block origin) {
            Block block = origin/*.clone()*/;

            if (block.getId() == AIR) {
                return true;
            } else if (!canPush(origin, this.moveDirection, false)) {
                return true;
            } else if (origin.equals(this.pistonPos)) {
                return true;
            } else if (this.toMove.contains(origin)) {
                return true;
            } else {
                int count = 1;

                if (count + this.toMove.size() > 12) {
                    return false;
                } else {
                    while (isSticky(block)) {
                        Block behind = origin.getSide(this.moveDirection.getOpposite(), count);

                        if (behind.getId() == AIR || !canStickTo(block, behind) || !canPush(behind, this.moveDirection, false) || behind.equals(this.pistonPos)) {
                            break;
                        }

                        ++count;

                        if (count + this.toMove.size() > 12) {
                            return false;
                        }
                        block = behind;
                    }

                    int blockCount = 0;

                    for (int step = count - 1; step >= 0; --step) {
                        Block aBlock = origin.getSide(this.moveDirection.getOpposite(), step);
                        if (aBlock.breakWhenPushed()) {
                            return true; // shouldn't be possible?
                        }
                        this.toMove.add(aBlock);
                        ++blockCount;
                    }

                    int steps = 1;

                    while (true) {
                        Block nextBlock = origin.getSide(this.moveDirection, steps);
                        int index = this.toMove.indexOf(nextBlock);

                        if (index > -1) {
                            this.reorderListAtCollision(blockCount, index);

                            for (int l = 0; l <= index + blockCount; ++l) {
                                Block b = this.toMove.get(l);

                                if (isSticky(b) && !this.addBranchingBlocks(b)) {
                                    return false;
                                }
                            }

                            return true;
                        }

                        if (nextBlock.getId() == AIR) {
                            return true;
                        }

                        if (!canPush(nextBlock, this.moveDirection, true) || nextBlock.equals(this.pistonPos)) {
                            return false;
                        }

                        if ((nextBlock instanceof BlockFlowable && !(nextBlock instanceof BlockEndPortal || nextBlock instanceof BlockNetherPortal)) || nextBlock.breakWhenPushed()) {
                            boolean exists = false;
                            for (Block b : this.toDestroy) {
                                if (b.x == nextBlock.x && b.y == nextBlock.y && b.z == nextBlock.z) {
                                    exists = true;
                                    break;
                                }
                            }
                            if (!exists) {
                                this.toDestroy.add(nextBlock);
                            }
                            return true;
                        }

                        if (this.toMove.size() >= 12) {
                            return false;
                        }

                        this.toMove.add(nextBlock);
                        ++blockCount;
                        ++steps;
                    }
                }
            }
        }

        private void reorderListAtCollision(int count, int index) {
            List<Block> list = new ArrayList<>(this.toMove.subList(0, index));
            List<Block> list1 = new ArrayList<>(this.toMove.subList(this.toMove.size() - count, this.toMove.size()));
            List<Block> list2 = new ArrayList<>(this.toMove.subList(index, this.toMove.size() - count));
            this.toMove.clear();
            this.toMove.addAll(list);
            this.toMove.addAll(list1);
            this.toMove.addAll(list2);
        }

        private boolean addBranchingBlocks(Block block) {
            for (BlockFace face : BlockFace.values()) {
                if (face.getAxis() == this.moveDirection.getAxis()) {
                    continue;
                }
                Block side = block.getSide(face);
                if (canStickTo(block, side) && !this.addBlockLine(side)) {
                    return false;
                }
            }

            return true;
        }

        /** Slime and honey blocks drag the blocks around them along. */
        private static boolean isSticky(Block block) {
            return block.getId() == SLIME_BLOCK || block.getId() == HONEY_BLOCK;
        }

        /** Slime and honey do not stick to each other. */
        private static boolean canStickTo(Block a, Block b) {
            if (a.getId() == HONEY_BLOCK && b.getId() == SLIME_BLOCK || a.getId() == SLIME_BLOCK && b.getId() == HONEY_BLOCK) {
                return false;
            }
            return (isSticky(a) || isSticky(b)) && a.canBePulled() && b.canBePulled();
        }

        public List<Block> getBlocksToMove() {
            return this.toMove;
        }

        public List<Block> getBlocksToDestroy() {
            return this.toDestroy;
        }
    }

    @Override
    public Item toItem() {
        return new ItemBlock(Block.get(this.getId(), 0), 0);
    }

    @Override
    public BlockFace getBlockFace() {
        return BlockFace.fromHorizontalIndex(this.getDamage() & 0x07);
    }
}
