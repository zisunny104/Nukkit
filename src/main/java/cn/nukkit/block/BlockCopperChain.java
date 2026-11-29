package cn.nukkit.block;

import cn.nukkit.item.Item;
import cn.nukkit.item.ItemBlock;
import cn.nukkit.utils.material.BlockType;

import cn.nukkit.Player;

public class BlockCopperChain extends BlockTransparentMeta implements CopperFamily {

    public BlockCopperChain() {
        this(0);
    }

    public BlockCopperChain(int meta) {
        super(meta);
    }

    @Override
    public int getId() {
        return COPPER_CHAIN;
    }

    @Override
    public String getName() {
        String oxidation = switch (this.getOxidizationLevel()) {
            case UNAFFECTED -> "";
            case EXPOSED -> "Exposed ";
            case WEATHERED -> "Weathered ";
            case OXIDIZED -> "Oxidized ";
        };
        return (this.isWaxed() ? "Waxed " : "") + oxidation + "Copper Chain";
    }

    @Override
    public BlockType getBlockType() {
        return BlockTypes.getFromLegacy(CopperBlockIds.originalChainId(this.getDamage()));
    }

    @Override
    public int getItemId() {
        return 255 - CopperBlockIds.originalChainId(this.getDamage());
    }

    @Override
    public Item toItem() {
        return new ItemBlock(this, CopperBlockIds.stateData(this.getId(), this.getDamage()), 1);
    }

    @Override
    public int[] getFamilyIds() {
        return CopperFamilies.CHAIN;
    }

    @Override
    public boolean canBeActivated() {
        return true;
    }

    @Override
    public boolean onActivate(Item item, Player player) {
        return CopperFamily.super.onActivate(item, player) || super.onActivate(item, player);
    }

    @Override
    public int onUpdate(int type) {
        int result = CopperFamily.super.onUpdate(type);
        return result != 0 ? result : super.onUpdate(type);
    }
}
