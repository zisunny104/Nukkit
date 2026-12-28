package cn.nukkit.block;

import cn.nukkit.item.Item;
import cn.nukkit.item.ItemBlock;
import cn.nukkit.utils.material.BlockType;

public class BlockCopperChain extends BlockCopperChainBase {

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
}
