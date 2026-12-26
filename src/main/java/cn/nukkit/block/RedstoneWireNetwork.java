package cn.nukkit.block;

import cn.nukkit.event.block.BlockRedstoneEvent;
import cn.nukkit.event.redstone.RedstoneUpdateEvent;
import cn.nukkit.level.Level;
import cn.nukkit.math.BlockFace;
import cn.nukkit.math.BlockFace.Plane;
import cn.nukkit.math.Vector3;
import cn.nukkit.utils.Hash;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * Recalculates the redstone dust that depends on one changed piece of dust.
 * <p>
 * The new strengths are worked out for all affected dust first, the way light is spread: dust that may have been fed by
 * the changed one is cleared, then the remaining sources fill it again. Only then the result is written, once for
 * each piece of dust, and the blocks around are updated, once each. An instance is used for one calculation.
 */
final class RedstoneWireNetwork {

    private static final int MAX_POWER = 15;
    private static final BlockFace[] FACES = BlockFace.values();

    /**
     * One piece of dust touched by the calculation.
     */
    private static final class Node {
        final Block block;
        final int oldPower;
        int power;
        /**
         * Strength before it was cleared
         */
        int clearedFrom;
        /**
         * Power from anything but dust, -1 until it is needed
         */
        int external = -1;
        /**
         * Whether plugins allow this dust to change, null until it is needed
         */
        Boolean changeable;

        Node(Block block, int power) {
            this.block = block;
            this.oldPower = power;
            this.power = power;
        }
    }

    private final Level level;
    private final Long2ObjectOpenHashMap<Block> blocks = new Long2ObjectOpenHashMap<>();
    private final Long2ObjectOpenHashMap<Node> nodes = new Long2ObjectOpenHashMap<>();
    /**
     * Touched dust in the order it was reached
     */
    private final List<Node> order = new ArrayList<>();
    /**
     * Dust to spread from, by its strength
     */
    @SuppressWarnings("unchecked")
    private final ArrayDeque<Node>[] spreading = new ArrayDeque[MAX_POWER + 1];

    RedstoneWireNetwork(Level level) {
        this.level = level;
    }

    /**
     * Bring dust and everything that depends on it up to date.
     *
     * @param wire dust whose surroundings changed; the update event was already called for it
     */
    void update(BlockRedstoneWire wire) {
        Node start = this.add(wire);
        start.changeable = true;

        int target = Math.max(this.externalPower(start), this.strongestSource(start) - 1);
        if (target == start.power) {
            return;
        }

        if (target < start.power) {
            this.clear(start);
        } else {
            start.power = target;
            this.queue(start);
        }
        this.spread();
        this.apply();
    }

    /**
     * Clear the dust and all dust that may have got its strength from it, then queue what still has a source.
     */
    private void clear(Node start) {
        ArrayDeque<Node> falling = new ArrayDeque<>();
        List<Node> cleared = new ArrayList<>();
        this.clear(start, falling);

        while (!falling.isEmpty()) {
            Node node = falling.poll();
            cleared.add(node);
            this.forEachConnected(node, false, reader -> {
                if (reader.power == 0) {
                    return;
                }
                if ((reader.power < node.clearedFrom || !this.hasSource(reader)) && this.isChangeable(reader)) {
                    this.clear(reader, falling);
                }
            });
        }

        for (Node node : cleared) {
            int power = Math.max(this.externalPower(node), this.strongestSource(node) - 1);
            if (power > node.power) {
                node.power = power;
                this.queue(node);
            }
        }
    }

    private void clear(Node node, ArrayDeque<Node> falling) {
        node.clearedFrom = node.power;
        node.power = 0;
        falling.add(node);
    }

    /**
     * Whether the strength of dust that was not cleared is still backed by something next to it.
     */
    private boolean hasSource(Node node) {
        return this.strongestSource(node) > node.power || this.externalPower(node) >= node.power;
    }

    private void queue(Node node) {
        ArrayDeque<Node> queue = this.spreading[node.power];
        if (queue == null) {
            queue = this.spreading[node.power] = new ArrayDeque<>();
        }
        queue.add(node);
    }

    /**
     * Raise the dust around the queued dust, strongest first so that each one is raised to its final strength at once.
     */
    private void spread() {
        for (int power = MAX_POWER; power > 1; power--) {
            ArrayDeque<Node> queue = this.spreading[power];
            if (queue == null) {
                continue;
            }
            int next = power - 1;
            while (!queue.isEmpty()) {
                Node node = queue.poll();
                if (node.power != power) {
                    continue; // raised further since it was queued
                }
                this.forEachConnected(node, false, reader -> {
                    if (reader.power < next && this.isChangeable(reader)) {
                        reader.power = next;
                        this.queue(reader);
                    }
                });
            }
        }
    }

    /**
     * Write the new strengths and update the blocks that can notice them.
     */
    private void apply() {
        LongLinkedOpenHashSet affected = new LongLinkedOpenHashSet();
        for (Node node : this.order) {
            if (node.power == node.oldPower) {
                continue;
            }
            Block block = node.block;
            this.level.getServer().getPluginManager().callEvent(new BlockRedstoneEvent(block, node.oldPower, node.power));
            block.setDamage((block.getDamage() & ~BlockRedstoneWire.POWER_MASK) | node.power);
            this.level.setBlock(block, block, false, false);

            int x = block.getFloorX();
            int y = block.getFloorY();
            int z = block.getFloorZ();
            boolean observed = false;
            for (BlockFace face : FACES) {
                int sideX = x + face.getXOffset();
                int sideY = y + face.getYOffset();
                int sideZ = z + face.getZOffset();
                affected.add(Hash.hashBlock(sideX, sideY, sideZ));
                Block sideBlock = this.blockAt(sideX, sideY, sideZ);
                observed |= sideBlock.getId() == Block.OBSERVER;
                // Dust powers the block it points at, which activates the blocks around that one
                if (sideBlock.isNormalBlock()) {
                    for (BlockFace side : FACES) {
                        affected.add(Hash.hashBlock(sideX + side.getXOffset(), sideY + side.getYOffset(), sideZ + side.getZOffset()));
                    }
                }
            }
            if (observed) {
                this.level.updateObservers(block);
            }
        }

        for (LongIterator iterator = affected.iterator(); iterator.hasNext(); ) {
            long hash = iterator.nextLong();
            int x = Hash.hashBlockX(hash);
            int y = Hash.hashBlockY(hash);
            int z = Hash.hashBlockZ(hash);
            int id = this.level.getBlockIdAt(x, y, z);
            // Dust that depends on the change has been calculated already
            if (id != Block.AIR && id != Block.REDSTONE_WIRE) {
                this.level.getBlock(x, y, z).onUpdate(Level.BLOCK_UPDATE_REDSTONE);
            }
        }
    }

    private Block blockAt(int x, int y, int z) {
        long hash = Hash.hashBlock(x, y, z);
        Block block = this.blocks.get(hash);
        if (block == null) {
            block = this.level.getBlock(x, y, z);
            this.blocks.put(hash, block);
        }
        return block;
    }

    private Node add(Block block) {
        Node node = new Node(block, block.getDamage() & BlockRedstoneWire.POWER_MASK);
        long hash = Hash.hashBlock(block.getFloorX(), block.getFloorY(), block.getFloorZ());
        this.blocks.put(hash, block);
        this.nodes.put(hash, node);
        this.order.add(node);
        return node;
    }

    /**
     * @return the dust at this position, or null
     */
    private Node nodeAt(int x, int y, int z) {
        Node node = this.nodes.get(Hash.hashBlock(x, y, z));
        if (node == null) {
            Block block = this.blockAt(x, y, z);
            if (block.getId() == Block.REDSTONE_WIRE) {
                node = this.add(block);
            }
        }
        return node;
    }

    private interface NodeConsumer {
        void accept(Node node);
    }

    /**
     * Visit the dust this dust takes its strength from, or the dust that takes its strength from this one. The two differ
     * because the signal can climb over transparent blocks but not come down on them, and the other way round.
     *
     * @param sources true for the dust it is fed by, false for the dust it feeds
     */
    private void forEachConnected(Node node, boolean sources, NodeConsumer consumer) {
        int x = node.block.getFloorX();
        int y = node.block.getFloorY();
        int z = node.block.getFloorZ();
        boolean coveredAbove = this.blockAt(x, y + 1, z).isNormalBlock();

        for (BlockFace face : Plane.HORIZONTAL) {
            int sideX = x + face.getXOffset();
            int sideZ = z + face.getZOffset();

            Node beside = this.nodeAt(sideX, y, sideZ);
            if (beside != null) {
                consumer.accept(beside);
                continue; // dust is no support for more dust above or below
            }

            boolean sideNormal = this.blockAt(sideX, y, sideZ).isNormalBlock();
            Node above = this.nodeAt(sideX, y + 1, sideZ);
            if (above != null && !coveredAbove && (!sources || sideNormal)) {
                consumer.accept(above);
            }
            Node below = this.nodeAt(sideX, y - 1, sideZ);
            if (below != null && !sideNormal && (sources || this.blockAt(x, y - 1, z).isNormalBlock())) {
                consumer.accept(below);
            }
        }
    }

    private int strongestSource(Node node) {
        int[] strongest = {0};
        this.forEachConnected(node, true, source -> strongest[0] = Math.max(strongest[0], source.power));
        return strongest[0];
    }

    private boolean isChangeable(Node node) {
        if (node.changeable == null) {
            RedstoneUpdateEvent event = new RedstoneUpdateEvent(node.block);
            this.level.getServer().getPluginManager().callEvent(event);
            node.changeable = !event.isCancelled();
        }
        return node.changeable;
    }

    /**
     * The strongest signal from the blocks next to the dust, without other dust.
     */
    private int externalPower(Node node) {
        if (node.external < 0) {
            int x = node.block.getFloorX();
            int y = node.block.getFloorY();
            int z = node.block.getFloorZ();
            int power = 0;
            for (int i = 0; i < FACES.length && power < MAX_POWER; i++) {
                BlockFace face = FACES[i];
                power = Math.max(power, this.powerFrom(x + face.getXOffset(), y + face.getYOffset(), z + face.getZOffset(), face));
            }
            node.external = Math.min(power, MAX_POWER);
        }
        return node.external;
    }

    private int powerFrom(int x, int y, int z, BlockFace face) {
        Block block = this.blockAt(x, y, z);
        if (block.getId() == Block.AIR || block.getId() == Block.REDSTONE_WIRE) {
            return 0;
        }
        int power = block.getWeakPower(face);
        if (!block.isNormalBlock()) {
            return power;
        }

        for (BlockFace side : FACES) {
            Block source = this.blockAt(x + side.getXOffset(), y + side.getYOffset(), z + side.getZOffset());
            // Dust powers a block only weakly, which does not reach other dust
            if (source.getId() != Block.AIR && source.getId() != Block.REDSTONE_WIRE) {
                power = Math.max(power, source.getStrongPower(side));
            }
        }
        return power;
    }
}
