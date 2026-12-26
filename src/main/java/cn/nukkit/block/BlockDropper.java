package cn.nukkit.block;

import cn.nukkit.Player;
import cn.nukkit.blockentity.BlockEntity;
import cn.nukkit.event.block.BlockDispenseEvent;
import cn.nukkit.blockentity.BlockEntityDropper;
import cn.nukkit.blockentity.BlockEntityHopper;
import cn.nukkit.entity.Entity;
import cn.nukkit.entity.item.EntityChestBoat;
import cn.nukkit.entity.item.EntityMinecartChest;
import cn.nukkit.entity.item.EntityMinecartHopper;
import cn.nukkit.inventory.ContainerInventory;
import cn.nukkit.inventory.ContainerTransfer;
import cn.nukkit.inventory.Inventory;
import cn.nukkit.inventory.InventoryHolder;
import cn.nukkit.item.Item;
import cn.nukkit.item.ItemBlock;
import cn.nukkit.item.ItemTool;
import cn.nukkit.level.Level;
import cn.nukkit.math.AxisAlignedBB;
import cn.nukkit.math.BlockFace;
import cn.nukkit.math.SimpleAxisAlignedBB;
import cn.nukkit.math.Vector3;
import cn.nukkit.nbt.tag.StringTag;
import cn.nukkit.network.protocol.LevelSoundEventPacket;
import cn.nukkit.utils.Faceable;

import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public class BlockDropper extends BlockSolidMeta implements Faceable {

    public BlockDropper() {
        this(0);
    }

    public BlockDropper(int meta) {
        super(meta);
    }

    @Override
    public int getId() {
        return DROPPER;
    }

    @Override
    public String getName() {
        return "Dropper";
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
    public boolean canBeActivated() {
        return true;
    }

    @Override
    public boolean place(Item item, Block block, Block target, BlockFace face, double fx, double fy, double fz, Player player) {
        if (player != null) {
            if (Math.abs(player.x - this.x) < 2 && Math.abs(player.z - this.z) < 2) {
                double y = player.y + player.getEyeHeight();

                if (y - this.y > 2) {
                    this.setDamage(BlockFace.UP.getIndex());
                } else if (this.y - y > 0) {
                    this.setDamage(BlockFace.DOWN.getIndex());
                } else {
                    this.setDamage(player.getHorizontalFacing().getOpposite().getIndex());
                }
            } else {
                this.setDamage(player.getHorizontalFacing().getOpposite().getIndex());
            }
        }

        this.getLevel().setBlock(block, this, true);

        BlockEntity.createBlockEntity(BlockEntity.DROPPER, this.getChunk(), BlockEntity.getDefaultCompound(this, BlockEntity.DROPPER));
        return true;
    }

    @Override
    public boolean onActivate(Item item, Player player) {
        if (player == null) {
            return false;
        }

        BlockEntity blockEntity = this.level.getBlockEntity(this);

        if (!(blockEntity instanceof BlockEntityDropper)) {
            return false;
        }

        if (blockEntity.namedTag.contains("Lock") && blockEntity.namedTag.get("Lock") instanceof StringTag) {
            if (!blockEntity.namedTag.getString("Lock").equals(item.getCustomName())) {
                return true;
            }
        }

        player.addWindow(((BlockEntityDropper) blockEntity).getInventory());
        return true;
    }

    @Override
    public BlockFace getBlockFace() {
        return BlockFace.fromIndex(this.getDamage() & 0x7);
    }

    @Override
    public Item toItem() {
        return new ItemBlock(Block.get(Block.DROPPER));
    }

    public Vector3 getDispensePosition() {
        BlockFace facing = getBlockFace();
        return this.add(
                0.5 + 0.7 * facing.getXOffset(),
                0.5 + 0.7 * facing.getYOffset(),
                0.5 + 0.7 * facing.getZOffset()
        );
    }

    public void dispense() {
        BlockEntity blockEntity = this.level.getBlockEntity(this);

        if (!(blockEntity instanceof BlockEntityDropper)) {
            return;
        }

        this.level.addLevelSoundEvent(this, LevelSoundEventPacket.SOUND_BLOCK_CLICK);

        int r = 1;
        int slot = -1;
        Item target = null;

        Inventory inv = ((BlockEntityDropper) blockEntity).getInventory();
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (Map.Entry<Integer, Item> entry : inv.getContents().entrySet()) {
            Item item = entry.getValue();

            if (!item.isNull() && random.nextInt(r++) == 0) {
                target = item;
                slot = entry.getKey();
            }
        }

        if (target != null) {
            target = target.clone();
            BlockDispenseEvent event = new BlockDispenseEvent(this, target.clone(), this.getSide(getBlockFace()));
            this.level.getServer().getPluginManager().callEvent(event);
            if (event.isCancelled()) {
                return;
            }
            InventoryHolder container = this.getFacingContainer();
            Block front = this.getSide(this.getBlockFace());
            if (front instanceof BlockComposter && this.getBlockFace() == BlockFace.DOWN) {
                if (!((BlockComposter) front).fill(target, null)) {
                    return;
                }
            } else if (container == null) {
                drop(target);
            } else {
                boolean wasEmpty = container.getInventory().isEmpty();
                if (!ContainerTransfer.insertOne((BlockEntityDropper) blockEntity, container, target, getBlockFace())) {
                    return; // no room: the item stays here
                }
                if (wasEmpty && container instanceof BlockEntityHopper) {
                    ((BlockEntityHopper) container).onReceiveIntoEmpty();
                }
            }

            target.count--;
            inv.setItem(slot, target);
        }
    }

    /**
     * The container this dropper puts its items into: a block, or a minecart or boat with an inventory.
     *
     * @return the container, or null if the items are dropped
     */
    private InventoryHolder getFacingContainer() {
        Vector3 pos = this.getSideVec(this.getBlockFace());
        BlockEntity blockEntity = this.level.getBlockEntity(pos);
        if (ContainerTransfer.accepts(blockEntity)) {
            return (InventoryHolder) blockEntity;
        }

        AxisAlignedBB bb = new SimpleAxisAlignedBB(pos.x, pos.y, pos.z, pos.x + 1, pos.y + 1, pos.z + 1);
        for (Entity entity : this.level.getCollidingEntities(bb)) {
            if (entity instanceof EntityMinecartChest || entity instanceof EntityMinecartHopper || entity instanceof EntityChestBoat) {
                return (InventoryHolder) entity;
            }
        }
        return null;
    }

    public void drop(Item item) {
        BlockFace face = this.getBlockFace();
        Vector3 dispensePos = this.getDispensePosition();

        if (face.getAxis() == BlockFace.Axis.Y) {
            dispensePos.y -= 0.125;
        } else {
            dispensePos.y -= 0.15625;
        }

        ThreadLocalRandom rand = ThreadLocalRandom.current();
        Vector3 motion = new Vector3();

        double offset = rand.nextDouble() * 0.1 + 0.2;

        motion.x = face.getXOffset() * offset;
        motion.y = 0.1;
        motion.z = face.getZOffset() * offset;

        motion.x += rand.nextGaussian() * 0.007499999832361937 * 6;
        motion.y += rand.nextGaussian() * 0.007499999832361937 * 6;
        motion.z += rand.nextGaussian() * 0.007499999832361937 * 6;

        Item i = item.clone();
        i.setCount(1);
        this.level.dropItem(dispensePos, i, motion);
    }

    @Override
    public boolean hasComparatorInputOverride() {
        return true;
    }

    @Override
    public int getComparatorInputOverride() {
        BlockEntity blockEntity = this.level.getBlockEntity(this);

        if (blockEntity instanceof BlockEntityDropper) {
            return ContainerInventory.calculateRedstone(((BlockEntityDropper) blockEntity).getInventory());
        }

        return 0;
    }

    public boolean isTriggered() {
        return (this.getDamage() & 8) > 0;
    }

    public void setTriggered(boolean value) {
        int i = 0;
        i |= getBlockFace().getIndex();

        if (value) {
            i |= 8;
        }

        this.setDamage(i);
    }

    @Override
    public int onUpdate(int type) {
        if (type == Level.BLOCK_UPDATE_SCHEDULED) {
            // triggered stays set while the power lasts, so it fires once per rising edge
            dispense();
            return type;
        } else if (type == Level.BLOCK_UPDATE_REDSTONE) {
            boolean powered = level.isBlockPowered(this);
            if (powered && !isTriggered()) {
                this.setTriggered(true);
                this.level.setBlock((int) this.x, (int) this.y, (int) this.z, BlockLayer.NORMAL, this, false, false, false); // No need to send this to client
                this.level.updateObservers(this);
                level.scheduleUpdate(this, this, 4);
            } else if (!powered && isTriggered()) {
                this.setTriggered(false);
                this.level.setBlock((int) this.x, (int) this.y, (int) this.z, BlockLayer.NORMAL, this, false, false, false); // No need to send this to client
                this.level.updateObservers(this);
            }

            return type;
        }

        return 0;
    }

    @Override
    public boolean canBePushed() {
        return false; // prevent item loss issue with pistons until a working implementation
    }
}
