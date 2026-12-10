package cn.nukkit.item;

// TODO: throwing needs the ice ball projectile entity and its freezing behavior, not verified yet
public class ItemIceBall extends Item {

    public ItemIceBall() {
        this(0, 1);
    }

    public ItemIceBall(Integer meta) {
        this(meta, 1);
    }

    public ItemIceBall(Integer meta, int count) {
        super(ICE_BALL, 0, count, "Ice Ball");
    }

    @Override
    public int getMaxStackSize() {
        return 16;
    }
}
