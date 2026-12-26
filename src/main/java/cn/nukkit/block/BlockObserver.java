package cn.nukkit.block;

import cn.nukkit.Player;
import cn.nukkit.event.redstone.RedstoneUpdateEvent;
import cn.nukkit.item.Item;
import cn.nukkit.item.ItemBlock;
import cn.nukkit.item.ItemTool;
import cn.nukkit.level.Level;
import cn.nukkit.math.BlockFace;
import cn.nukkit.math.Vector3;
import cn.nukkit.utils.Faceable;

public class BlockObserver extends BlockSolidMeta implements Faceable {

    /**
     * Game ticks from a change to the pulse, and the length of the pulse
     */
    private static final int DELAY = 2;

    /**
     * Where the block update happens. Used to check whether this observer should detect it.
     */
    private Vector3 updatePos;

    public BlockObserver() {
        this(0);
    }

    public BlockObserver(int meta) {
        super(meta);
    }

    @Override
    public int getId() {
        return OBSERVER;
    }

    @Override
    public String getName() {
        return "Observer";
    }

    @Override
    public double getHardness() {
        return 3.5;
    }

    @Override
    public double getResistance() {
        return 17.5;
    }

    @Override
    public int getToolType() {
        return ItemTool.TYPE_PICKAXE;
    }

    @Override
    public Item[] getDrops(Item item) {
        if (item.isPickaxe()) {
            return new Item[]{
                    Item.get(Item.OBSERVER, 0, 1)
            };
        } else {
            return new Item[0];
        }
    }

    @Override
    public boolean canHarvestWithHand() {
        return false;
    }

    @Override
    public boolean place(Item item, Block block, Block target, BlockFace face, double fx, double fy, double fz, Player player) {
        if (player != null) {
            if (Math.abs(player.x - this.x) < 2 && Math.abs(player.z - this.z) < 2) {
                double y = player.y + player.getEyeHeight();

                if (y - this.y > 2) {
                    this.setDamage(BlockFace.DOWN.getIndex());
                } else if (this.y - y > 0) {
                    this.setDamage(BlockFace.UP.getIndex());
                } else {
                    this.setDamage(player.getHorizontalFacing().getIndex());
                }
            } else {
                this.setDamage(player.getHorizontalFacing().getIndex());
            }
        }

        return this.getLevel().setBlock(this, this, true, true);
    }

    @Override
    public BlockFace getBlockFace() {
        return BlockFace.fromIndex(this.getDamage() & 0x07);
    }

    @Override
    public int onUpdate(int type) {
        if (type == Level.BLOCK_UPDATE_NORMAL) {
            if (this.getSideVec(this.getBlockFace()).equals(this.updatePos)) {
                this.onObservedChange();
            }
        } else if (type == Level.BLOCK_UPDATE_SCHEDULED) {
            this.switchPower();
        }
        return type;
    }

    /**
     * The block this observer looks at changed: start a pulse after the observer delay. A change during a pulse is missed.
     */
    public void onObservedChange() {
        Block current = this.level.getBlock(this); // updates are queued with the observer of that moment
        if (!(current instanceof BlockObserver)) {
            return;
        }
        // An observer that is on without a pending update lost it with its chunk: this turns it off again
        if (!((BlockObserver) current).isPowered() || !this.level.isBlockTickPending(this, this)) {
            this.level.scheduleUpdate(current, DELAY);
        }
    }

    /**
     * A piston moved this observer: it pulses at once, without the usual delay.
     */
    @Override
    protected void onMovedByPiston() {
        if (this.isPowered()) {
            this.setPowered(false); // a pulse does not go on at the new place
        }
        this.switchPower();
    }

    /**
     * Turn the pulse on, or off again, unless a plugin cancels it.
     */
    private void switchPower() {
        RedstoneUpdateEvent ev = new RedstoneUpdateEvent(this);
        this.level.getServer().getPluginManager().callEvent(ev);
        if (ev.isCancelled()) {
            return;
        }

        this.setPowered(!this.isPowered());
        this.level.setBlock(this, this, false, false);
        this.level.updateObservers(this);
        Vector3 back = this.getSideVec(this.getBlockFace().getOpposite());
        this.level.getBlock(back).onUpdate(Level.BLOCK_UPDATE_REDSTONE);
        this.level.updateAroundRedstone(back, this.getBlockFace());

        if (this.isPowered()) {
            this.level.scheduleUpdate(this, DELAY);
        }
    }

    @Override
    public Item toItem() {
        return new ItemBlock(Block.get(Block.OBSERVER));
    }

    @Override
    public boolean isPowerSource() {
        return true;
    }

    @Override
    public int getStrongPower(BlockFace side) {
        return this.isPowered() && side == this.getBlockFace() ? 15 : 0;
    }

    @Override
    public int getWeakPower(BlockFace face) {
        return this.getStrongPower(face);
    }

    public boolean isPowered() {
        return (this.getDamage() & 0x8) == 0x8;
    }

    public void setPowered(boolean powered) {
        this.setDamage((this.getDamage() & 0x7) | (powered ? 0x8 : 0x0));
    }

    @Override
    public Block setUpdatePos(Vector3 pos) {
        this.updatePos = pos;
        return this;
    }
}
