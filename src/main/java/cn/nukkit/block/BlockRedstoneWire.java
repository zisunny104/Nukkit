package cn.nukkit.block;

import cn.nukkit.Player;
import cn.nukkit.event.redstone.RedstoneUpdateEvent;
import cn.nukkit.item.Item;
import cn.nukkit.level.Level;
import cn.nukkit.math.BlockFace;
import cn.nukkit.math.BlockFace.Plane;
import cn.nukkit.math.Vector3;
import cn.nukkit.utils.BlockColor;

/**
 * @author Angelic47
 * Nukkit Project
 */
public class BlockRedstoneWire extends BlockFlowable {

    public BlockRedstoneWire() {
        this(0);
    }

    public BlockRedstoneWire(int meta) {
        super(meta);
    }

    @Override
    public String getName() {
        return "Redstone Wire";
    }

    @Override
    public int getId() {
        return REDSTONE_WIRE;
    }

    @Override
    public boolean place(Item item, Block block, Block target, BlockFace face, double fx, double fy, double fz, Player player) {
        if (block instanceof BlockWater || block.level.isBlockWaterloggedAt(block.getChunk(), (int) block.x, (int) block.y, (int) block.z)) {
            return false;
        }

        if (!canStayOnFullSolid(block.down())) {
            return false;
        }

        this.getLevel().setBlock(block, this, true, false);
        this.level.updateObservers(this);
        new RedstoneWireNetwork(this.level).update(this);
        for (BlockFace blockFace : BlockFace.values()) {
            this.level.updateAroundRedstone(this.getSideVec(blockFace), blockFace.getOpposite());
        }
        this.refreshConnections();

        for (BlockFace blockFace : Plane.VERTICAL) {
            this.level.updateAroundRedstone(this.getSideVec(blockFace), blockFace.getOpposite());
        }

        for (BlockFace blockFace : Plane.VERTICAL) {
            this.updateAround(this.getSideVec(blockFace), blockFace.getOpposite());
        }

        for (BlockFace blockFace : Plane.HORIZONTAL) {
            Vector3 v = this.getSideVec(blockFace);

            if (this.level.getBlock(v).isNormalBlock()) {
                this.updateAround(v.getSideVec(BlockFace.UP), BlockFace.DOWN);
            } else {
                this.updateAround(v.getSideVec(BlockFace.DOWN), BlockFace.UP);
            }
        }
        return true;
    }

    private void updateAround(Vector3 pos, BlockFace face) {
        if (this.level.getBlockIdAt((int) pos.x, (int) pos.y, (int) pos.z) == Block.REDSTONE_WIRE) {
            this.level.updateAroundRedstone(pos, face);

            for (BlockFace side : BlockFace.values()) {
                this.level.updateAroundRedstone(pos.getSideVec(side), side.getOpposite());
            }
        }
    }

    /** Data bits 0-3 are the signal strength, bits 4-11 the official connections north, east, south, west (none 0, side 1, up 2, two bits each). */
    static final int POWER_MASK = 0x0F;
    private static final int CONNECTION_SHIFT = 4;
    private static final BlockFace[] CONNECTION_FACES = {BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST};

    /** The signal strength; getDamage() also holds the connection bits. */
    public int getPower() {
        return this.getDamage() & POWER_MASK;
    }

    private void refreshConnections() {
        if (this.level == null || this.level.getProvider() instanceof cn.nukkit.level.format.anvil.Anvil) {
            return;
        }
        // The updates sent before this may have changed the dust again
        Block current = this.level.getBlock(this);
        if (!(current instanceof BlockRedstoneWire)) {
            return;
        }
        this.setDamage(current.getDamage());
        int meta = this.getPower();
        boolean upFree = !this.up().isNormalBlock();
        for (int i = 0; i < CONNECTION_FACES.length; i++) {
            BlockFace face = CONNECTION_FACES[i];
            Block sideBlock = this.getSide(face);
            boolean normal = sideBlock.isNormalBlock();
            int state = 0;
            if (normal && upFree && canConnectUpwardsTo(sideBlock.up())) {
                state = 2;
            } else if (canConnectTo(sideBlock, face) || (!normal && canConnectUpwardsTo(sideBlock.down()))) {
                state = 1;
            }
            meta |= state << (CONNECTION_SHIFT + i * 2);
        }
        if (meta != this.getDamage()) {
            this.setDamage(meta);
            this.level.setBlock(this, this, true, true);
            if (this.getPower() > 0) {
                // Lit dust that turns away from a block no longer powers it, nor what is behind that block
                for (BlockFace face : BlockFace.values()) {
                    this.level.updateAroundRedstone(this.getSideVec(face), null);
                }
            }
        }
    }

    @Override
    public boolean onBreak(Item item) {
        this.getLevel().setBlock(this, Block.get(BlockID.AIR), true, true);

        this.level.updateAroundRedstone(this, null);

        for (BlockFace blockFace : BlockFace.values()) {
            this.level.updateAroundRedstone(this.getSideVec(blockFace), null);
        }

        for (BlockFace blockFace : Plane.HORIZONTAL) {
            Vector3 v = this.getSideVec(blockFace);

            if (this.level.getBlock(v).isNormalBlock()) {
                this.updateAround(v.getSideVec(BlockFace.UP), BlockFace.DOWN);
            } else {
                this.updateAround(v.getSideVec(BlockFace.DOWN), BlockFace.UP);
            }
        }
        return true;
    }

    @Override
    public Item toItem() {
        return Item.get(Item.REDSTONE_DUST);
    }

    @Override
    public BlockColor getColor() {
        return BlockColor.AIR_BLOCK_COLOR;
    }

    @Override
    public int onUpdate(int type) {
        if (type != Level.BLOCK_UPDATE_NORMAL && type != Level.BLOCK_UPDATE_REDSTONE) {
            return 0;
        }

        if (type == Level.BLOCK_UPDATE_NORMAL && !canStayOnFullSolid(this.down())) {
            this.getLevel().useBreakOn(this);
            return Level.BLOCK_UPDATE_NORMAL;
        }

        // Redstone event
        RedstoneUpdateEvent ev = new RedstoneUpdateEvent(this);
        getLevel().getServer().getPluginManager().callEvent(ev);
        if (ev.isCancelled()) {
            return 0;
        }

        // Updates are queued with the block of that moment: make sure it still exists and continue with its current state
        Block current = this.level.getBlock(this);
        if (!(current instanceof BlockRedstoneWire)) {
            return 0;
        }

        BlockRedstoneWire wire = (BlockRedstoneWire) current;
        new RedstoneWireNetwork(this.level).update(wire);
        wire.refreshConnections();

        return Level.BLOCK_UPDATE_REDSTONE;
    }

    public boolean canBePlacedOn(Vector3 v) {
        return canStayOnFullSolid(this.level.getBlock(v));
    }

    public int getStrongPower(BlockFace side) {
        return this.getWeakPower(side);
    }

    public int getWeakPower(BlockFace side) {
        int power = this.getPower();
        if (power == 0 || side == BlockFace.UP) {
            return power;
        }
        if (side == BlockFace.DOWN) {
            return 0;
        }

        BlockFace to = side.getOpposite();
        if (turnsTo(this.getSide(to), to)) {
            return power;
        }
        if (this.isPowerSourceAt(side)) {
            // Straight through, unless the dust turns to one of the other sides
            return this.isPowerSourceAt(side.rotateYCCW()) || this.isPowerSourceAt(side.rotateY()) ? 0 : power;
        }
        for (BlockFace face : Plane.HORIZONTAL) {
            if (face != side && this.isPowerSourceAt(face)) {
                return 0;
            }
        }
        return power;
    }

    private boolean isPowerSourceAt(BlockFace side) {
        Block sideBlock = this.getSide(side);
        boolean sideBlockIsNormal = sideBlock.isNormalBlock();
        return (sideBlockIsNormal && !this.up().isNormalBlock() && canConnectUpwardsTo(sideBlock.up())) ||
                (canConnectTo(sideBlock, side) || (!sideBlockIsNormal && canConnectUpwardsTo(sideBlock.down())));
    }

    protected static boolean canConnectUpwardsTo(Block block) {
        return canConnectTo(block, null);
    }

    protected static boolean canConnectTo(Block block, BlockFace side) {
        if (block.getId() == Block.REDSTONE_WIRE) {
            return true;
        } else if (BlockRedstoneDiode.isDiode(block)) {
            BlockFace face = ((BlockRedstoneDiode) block).getFacing();
            return face == side || face.getOpposite() == side;
        } else if (block instanceof BlockObserver) {
            return ((BlockObserver) block).getBlockFace() == side; // only at the side that gives power
        } else {
            return side != null && (block.isPowerSource() || turnsTo(block, side));
        }
    }

    /**
     * Dust turns to some blocks that only receive power: pistons, except at the side of their head, target blocks and bells.
     *
     * @param side side of the dust the block is at
     */
    private static boolean turnsTo(Block block, BlockFace side) {
        if (block instanceof BlockPistonBase) {
            return ((BlockPistonBase) block).getFacing() != side.getOpposite();
        }
        return block.getId() == TARGET || block.getId() == BELL;
    }

    @Override
    public boolean isPowerSource() {
        return true;
    }

    @Override
    public boolean breakWhenPushed() {
        return true;
    }
}
