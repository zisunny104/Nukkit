package cn.nukkit.item;

public class ItemRecordFlurry extends ItemRecord {

    public ItemRecordFlurry() {
        this(0, 1);
    }

    public ItemRecordFlurry(Integer meta) {
        this(meta, 1);
    }

    public ItemRecordFlurry(Integer meta, int count) {
        super(MUSIC_DISC_FLURRY, meta, count);
    }

    @Override
    public String getSoundId() {
        return "record.flurry";
    }

    @Override
    public String getDiscName() {
        return "Flurry";
    }
}
