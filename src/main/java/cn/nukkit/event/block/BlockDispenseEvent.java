package cn.nukkit.event.block;

import cn.nukkit.block.Block;
import cn.nukkit.event.Cancellable;
import cn.nukkit.event.HandlerList;
import cn.nukkit.item.Item;
import lombok.Getter;

/**
 * Called before a dispenser or dropper acts on an item. Cancelling keeps the item in the block.
 * The target is the block in front, where liquids, fire and blocks end up and which containers a dropper fills,
 * so protection plugins can stop a dispenser outside an area from acting on the inside of it.
 */
public class BlockDispenseEvent extends BlockEvent implements Cancellable {

    private static final HandlerList handlers = new HandlerList();

    public static HandlerList getHandlers() {
        return handlers;
    }

    /** The item about to be dispensed. */
    @Getter
    private final Item item;

    /** The block in front of the dispenser or dropper. */
    @Getter
    private final Block target;

    public BlockDispenseEvent(Block block, Item item, Block target) {
        super(block);
        this.item = item;
        this.target = target;
    }
}
