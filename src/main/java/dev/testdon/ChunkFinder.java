package dev.testdon;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.WorldChunk;

public final class ChunkFinder {

    private ChunkFinder() {}

    private static final Map<Long, ChunkData> RESULTS =
        new HashMap<>();

    private static final Map<Long, Long> LAST_SCAN =
        new HashMap<>();

    private static final long SCAN_INTERVAL = 5000L;

    // Keep results longer because scanning is now gradual.
    private static final long RESULT_TIMEOUT = 60000L;

    private static final int MINIMUM_ELEMENTS = 3;

    public record ChunkData(
        int storage,
        int machines,
        int redstone,
        int total
    ) {}

    public static void scan(WorldChunk chunk) {

        long now = System.currentTimeMillis();

        ChunkPos pos = chunk.getPos();
        long key = pos.toLong();

        Long previous = LAST_SCAN.get(key);

        if (previous != null
                && now - previous < SCAN_INTERVAL) {
            return;
        }

        LAST_SCAN.put(key, now);

        int storage = 0;
        int machines = 0;
        int redstone = 0;

        // Storage and machine block entities
        for (var entry : chunk.getBlockEntities().entrySet()) {

            Block block =
                chunk.getBlockState(entry.getKey()).getBlock();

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

        // Redstone components
        BlockPos.Mutable mutable = new BlockPos.Mutable();

        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {

                for (int y = chunk.getBottomY();
                     y < chunk.getTopY(); y++) {

                    mutable.set(
                        pos.getStartX() + x,
                        y,
                        pos.getStartZ() + z
                    );

                    Block block =
                        chunk.getBlockState(mutable).getBlock();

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

        if (total >= MINIMUM_ELEMENTS) {

            RESULTS.put(
                key,
                new ChunkData(
                    storage,
                    machines,
                    redstone,
                    total
                )
            );

        } else {

            RESULTS.remove(key);
        }
    }

    // Total detected elements
    public static Map<Long, Integer> snapshot() {

        removeExpired();

        Map<Long, Integer> result = new HashMap<>();

        for (Map.Entry<Long, ChunkData> entry :
                RESULTS.entrySet()) {

            result.put(
                entry.getKey(),
                entry.getValue().total()
            );
        }

        return Map.copyOf(result);
    }

    // Detailed detected elements
    public static Map<Long, ChunkData> snapshotDetails() {

        removeExpired();

        return Map.copyOf(RESULTS);
    }

    // Remove outdated results
    private static void removeExpired() {

        long now = System.currentTimeMillis();

        Iterator<Map.Entry<Long, Long>> iterator =
            LAST_SCAN.entrySet().iterator();

        while (iterator.hasNext()) {

            Map.Entry<Long, Long> entry =
                iterator.next();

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
