package cn.nukkit.block;

import cn.nukkit.Player;
import cn.nukkit.entity.Entity;
import cn.nukkit.entity.EntityLiving;
import cn.nukkit.entity.item.EntityArmorStand;
import cn.nukkit.entity.mob.EntityStray;
import cn.nukkit.item.Item;
import cn.nukkit.item.ItemBlock;
import cn.nukkit.item.ItemTool;
import cn.nukkit.item.enchantment.Enchantment;
import cn.nukkit.level.GameRule;
import cn.nukkit.level.Level;
import cn.nukkit.level.particle.DestroyBlockParticle;
import cn.nukkit.math.BlockFace;
import cn.nukkit.math.SimpleAxisAlignedBB;
import cn.nukkit.utils.BlockColor;

/**
 * Cracks while players or mobs stand on it: one stage on arrival, then one every 24 ticks, and breaks after the third.
 */
public class BlockBrittleIce extends BlockTransparentMeta {

    private static final int STAGE_TICKS = 24;
    private static final int LAST_STAGE = 3;

    public BlockBrittleIce() {
        this(0);
    }

    public BlockBrittleIce(int meta) {
        super(meta);
    }

    @Override
    public int getId() {
        return BRITTLE_ICE;
    }

    @Override
    public String getName() {
        return "Brittle Ice";
    }

    @Override
    public double getHardness() {
        return 0.5;
    }

    @Override
    public double getResistance() {
        return 0.5;
    }

    @Override
    public double getFrictionFactor() {
        return 0.98;
    }

    @Override
    public int getToolType() {
        return ItemTool.TYPE_PICKAXE;
    }

    /**
     * Whether this entity cracks the ice it stands on. Frostbites and strays do not.
     */
    public static boolean cracks(Entity entity) {
        if (entity instanceof Player) {
            if (((Player) entity).isSpectator()) {
                return false;
            }
        } else if (!(entity instanceof EntityLiving || entity instanceof EntityArmorStand) || entity instanceof EntityStray) {
            return false;
        }
        return entity.getLevel().getGameRules().getBoolean(GameRule.MOB_GRIEFING);
    }

    public void step() {
        if (!this.getLevel().isUpdateScheduled(this, this)) {
            this.advance();
        }
    }

    private void advance() {
        if (this.getDamage() < LAST_STAGE) {
            this.setDamage(this.getDamage() + 1);
            this.getLevel().setBlock(this, this, true, false);
            this.getLevel().scheduleUpdate(this, STAGE_TICKS);
            return;
        }

        this.getLevel().addParticle(new DestroyBlockParticle(this.add(0.5, 0.5, 0.5), this));
        this.getLevel().setBlock(this, Block.get(AIR), true, true);

        for (BlockFace face : BlockFace.values()) {
            Block side = this.getSide(face);
            if (side.getId() == BRITTLE_ICE && side.getDamage() < LAST_STAGE) {
                side.setDamage(side.getDamage() + 1);
                this.getLevel().setBlock(side, side, true, false);
            }
        }
    }

    @Override
    public int onUpdate(int type) {
        if (type == Level.BLOCK_UPDATE_SCHEDULED) {
            for (Entity entity : this.getLevel().getNearbyEntities(new SimpleAxisAlignedBB(this.x, this.y + 1, this.z, this.x + 1, this.y + 1.25, this.z + 1))) {
                if (cracks(entity)) {
                    this.advance();
                    break;
                }
            }
            return type;
        }
        return 0;
    }

    @Override
    public Item[] getDrops(Item item) {
        return item.hasEnchantment(Enchantment.ID_SILK_TOUCH) ? new Item[]{this.toItem()} : new Item[0];
    }

    @Override
    public Item toItem() {
        return new ItemBlock(Block.get(this.getId(), 0), 0);
    }

    @Override
    public BlockColor getColor() {
        return BlockColor.ICE_BLOCK_COLOR;
    }
}
