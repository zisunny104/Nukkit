package cn.nukkit.inventory;

import cn.nukkit.Server;
import cn.nukkit.blockentity.BlockEntityBrewingStand;
import cn.nukkit.blockentity.BlockEntityCampfire;
import cn.nukkit.blockentity.BlockEntityCrafter;
import cn.nukkit.blockentity.BlockEntityFurnace;
import cn.nukkit.event.inventory.InventoryMoveItemEvent;
import cn.nukkit.item.Item;
import cn.nukkit.math.BlockFace;

/**
 * Moves single items into a container the way blocks like the dropper do.
 */
public final class ContainerTransfer {

    private static final int FURNACE_SMELTING = 0;
    private static final int FURNACE_FUEL = 1;
    private static final int BREWING_INGREDIENT = 0;
    private static final int BREWING_FUEL = 4;

    private ContainerTransfer() {
    }

    /**
     * Whether items can be put into this holder by blocks at all.
     */
    public static boolean accepts(Object holder) {
        return holder instanceof InventoryHolder && !(holder instanceof BlockEntityCampfire);
    }

    /**
     * Put one item into a container, unless it has no room for it or a plugin cancels the {@link InventoryMoveItemEvent}.
     * The caller takes the item out of its own inventory when this succeeds.
     *
     * @param source    block entity the item comes from
     * @param target    holder of the container, see {@link #accepts}
     * @param item      item to move, only one of it is used
     * @param direction direction the item moves in, which decides the slots of furnaces and brewing stands
     * @return whether the item is in the container now
     */
    public static boolean insertOne(InventoryHolder source, InventoryHolder target, Item item, BlockFace direction) {
        Item one = item.clone();
        one.setCount(1);

        Inventory inventory = target.getInventory();
        int slot = findSlot(target, inventory, one, direction);
        if (slot < 0) {
            return false;
        }

        InventoryMoveItemEvent event = new InventoryMoveItemEvent(source.getInventory(), inventory, source, one.clone(), InventoryMoveItemEvent.Action.SLOT_CHANGE);
        Server.getInstance().getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return false;
        }

        Item current = inventory.getItem(slot);
        if (!canStack(inventory, current, one)) {
            return false; // a plugin changed the container
        }
        one.setCount(current.isNull() ? 1 : current.getCount() + 1);
        return inventory.setItem(slot, one);
    }

    private static int findSlot(InventoryHolder holder, Inventory inventory, Item item, BlockFace direction) {
        if (holder instanceof BlockEntityFurnace) {
            if (direction == BlockFace.DOWN) {
                return findSlot(inventory, item, FURNACE_SMELTING, FURNACE_SMELTING);
            }
            return Fuel.duration.containsKey(item.getId()) ? findSlot(inventory, item, FURNACE_FUEL, FURNACE_FUEL) : -1;
        }

        if (holder instanceof BlockEntityBrewingStand) {
            boolean bottle = item.getId() == Item.GLASS_BOTTLE || item.getId() == Item.POTION || item.getId() == Item.SPLASH_POTION || item.getId() == Item.LINGERING_POTION;
            if (direction == BlockFace.DOWN) {
                return bottle ? -1 : findSlot(inventory, item, BREWING_INGREDIENT, BREWING_INGREDIENT);
            }
            if (item.getId() == Item.BLAZE_POWDER) {
                return findSlot(inventory, item, BREWING_FUEL, BREWING_FUEL);
            }
            if (bottle) {
                for (int slot = BREWING_INGREDIENT + 1; slot < BREWING_FUEL; slot++) {
                    if (inventory.getItem(slot).isNull()) {
                        return slot;
                    }
                }
            }
            return -1;
        }

        if (holder instanceof BlockEntityCrafter) {
            // The free slot with the fewest items comes first, so that a recipe fills up evenly
            int best = -1;
            int bestCount = Integer.MAX_VALUE;
            for (int slot = 0; slot < inventory.getSize(); slot++) {
                Item current = inventory.getItem(slot);
                int count = current.isNull() ? 0 : current.getCount();
                if (!((BlockEntityCrafter) holder).isSlotDisabled(slot) && count < bestCount && canStack(inventory, current, item)) {
                    best = slot;
                    bestCount = count;
                }
            }
            return best;
        }

        // Shulker boxes refuse some items
        return inventory.canAddItem(item) ? findSlot(inventory, item, 0, inventory.getSize() - 1) : -1;
    }

    /**
     * The first slot that already has this item, else the first empty one.
     */
    private static int findSlot(Inventory inventory, Item item, int first, int last) {
        int empty = -1;
        for (int slot = first; slot <= last; slot++) {
            Item current = inventory.getItem(slot);
            if (current.isNull()) {
                if (empty < 0) {
                    empty = slot;
                }
            } else if (canStack(inventory, current, item)) {
                return slot;
            }
        }
        return empty;
    }

    private static boolean canStack(Inventory inventory, Item current, Item item) {
        return current.isNull() || current.equals(item, true, true)
                && current.getCount() < Math.min(current.getMaxStackSize(), inventory.getMaxStackSize());
    }
}
