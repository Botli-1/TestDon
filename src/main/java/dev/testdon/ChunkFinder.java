package dev.testdon;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.WorldChunk;

public final class ChunkFinder {

    private ChunkFinder() {}

    private static final Map<Long, Integer> RESULTS = new HashMap<>();
    private static final Map<Long, Long> LAST_SCAN = new HashMap<>();

    private static final long SCAN_INTERVAL = 5000L;
    private static final long RESULT_TIMEOUT = 15000L;

    public static void scan(WorldChunk chunk) {
        long now = System.currentTimeMillis();

        ChunkPos pos = chunk.getPos();
        long key = pos.toLong();

        Long previous = LAST_SCAN.get(key);

        if (previous != null && now - previous < SCAN_INTERVAL) {
            return;
        }

        LAST_SCAN.put(key, now);

        int storage = 0;
        int machines = 0;
        int redstone = 0;

        for (var entry : chunk.getBlockEntities().entrySet()) {
            Block block = chunk.getBlockState(entry.getKey()).getBlock();

            if (block == Blocks.CHEST
                    || block == Blocks.TRAPPED_CHEST
                    || block == Blocks.ENDER_CHEST
                    || block == Blocks.BARREL
                    || block instanceof ShulkerBoxBlock) {
                storage++;
            }

            if (block == Blocks.HOPPER
                    || block == Blocks.FURNACE
                    || block == Blocks.BLAST_FURNACE
                    || block == Blocks.SMOKER
                    || block == Blocks.DISPENSER
                    || block == Blocks.DROPPER) {
                machines++;
            }
        }

        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                for (int y = chunk.getBottomY(); y < chunk.getTopY(); y++) {
                    Block block = chunk.getBlockState(
                        new net.minecraft.util.math.BlockPos(
                            pos.getStartX() + x,
                            y,
                            pos.getStartZ() + z
                        )
                    ).getBlock();

                    if (block == Blocks.REDSTONE_WIRE
                            || block == Blocks.REPEATER
                            || block == Blocks.COMPARATOR
                            || block == Blocks.OBSERVER) {
                        redstone++;
                    }
                }
            }
        }

        int total = storage + machines + redstone;

        if (total >= 3) {
            RESULTS.put(key, total);
        } else {
            RESULTS.remove(key);
        }
    }

    public static Map<Long, Integer> snapshot() {
        removeExpired();
        return Map.copyOf(RESULTS);
    }

    private static void removeExpired() {
        long now = System.currentTimeMillis();

        Iterator<Map.Entry<Long, Long>> iterator =
            LAST_SCAN.entrySet().iterator();

        while (iterator.hasNext()) {
            Map.Entry<Long, Long> entry = iterator.next();

            if (now - entry.getValue() > RESULT_TIMEOUT) {
                RESULTS.remove(entry.getKey());
                iterator.remove();
            }
        }
    }

    public static void clear() {
        RESULTS.clear();
        LAST_SCAN.clear();
    }
}
