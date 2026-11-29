package dev.testdon;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.VertexFormat;

import dev.testdon.mixin.RenderLayerAccessor;
import dev.testdon.mixin.RenderPipelinesAccessor;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;

import net.minecraft.block.Blocks;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.block.BarrelBlock;
import net.minecraft.block.HopperBlock;
import net.minecraft.block.DispenserBlock;
import net.minecraft.block.DropperBlock;
import net.minecraft.block.AbstractFurnaceBlock;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderSetup;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;

import net.minecraft.entity.Entity;

import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;

import net.minecraft.world.chunk.WorldChunk;

public final class ThroughWallRenderer {

    private ThroughWallRenderer() {}

    private static final List<BlockPos> CHEST_POSITIONS =
        new ArrayList<>();

    // Gradual Chunk Finder scanning
    private static final List<ChunkPos> CHUNK_FINDER_QUEUE =
        new ArrayList<>();

    private static int chunkFinderIndex = 0;

    private static int lastChunkFinderCenterX = Integer.MIN_VALUE;
    private static int lastChunkFinderCenterZ = Integer.MIN_VALUE;
    private static int lastChunkFinderRadius = -1;

    private static Object lastChunkFinderWorld = null;

    private static long lastChestScan = 0L;

    private static RenderLayer createLayer(
            String name,
            String pipelineName,
            DepthTestFunction depthTest
    ) {
        RenderPipeline pipeline =
            RenderPipelinesAccessor.register(
                RenderPipeline.builder(
                    RenderPipelinesAccessor.getPositionColorSnippet()
                )
                .withLocation(
                    Identifier.of("testdon", "pipeline/" + pipelineName)
                )
                .withVertexFormat(
                    VertexFormats.POSITION_COLOR,
                    VertexFormat.DrawMode.QUADS
                )
                .withBlend(BlendFunction.TRANSLUCENT)
                .withDepthTestFunction(depthTest)
                .withDepthWrite(false)
                .withCull(false)
                .build()
            );

        return RenderLayerAccessor.testdon$create(
            name,
            RenderSetup.builder(pipeline).translucent().build()
        );
    }

    private static final RenderLayer THROUGH_WALLS_LAYER =
        createLayer(
            "testdon_through_walls",
            "through_walls",
            DepthTestFunction.NO_DEPTH_TEST
        );

    private static final RenderLayer NORMAL_LAYER =
        createLayer(
            "testdon_normal",
            "normal",
            DepthTestFunction.LEQUAL_DEPTH_TEST
        );

    public static void register() {
        WorldRenderEvents.AFTER_ENTITIES.register(
            ThroughWallRenderer::render
        );
    }

    // Container type detection
    private static boolean isContainerEnabled(
            net.minecraft.block.BlockState state
    ) {
        var block = state.getBlock();

        if (state.isOf(Blocks.CHEST))
            return TestDonSettings.chestNormal;

        if (state.isOf(Blocks.TRAPPED_CHEST))
            return TestDonSettings.chestTrapped;

        if (state.isOf(Blocks.ENDER_CHEST))
            return TestDonSettings.chestEnder;

        if (block instanceof ShulkerBoxBlock)
            return TestDonSettings.chestShulker;

        if (block instanceof BarrelBlock)
            return TestDonSettings.chestBarrel;

        if (block instanceof HopperBlock)
            return TestDonSettings.chestHopper;

        if (block instanceof DispenserBlock)
            return TestDonSettings.chestDispenser;

        if (block instanceof DropperBlock)
            return TestDonSettings.chestDropper;

        if (block instanceof AbstractFurnaceBlock)
            return TestDonSettings.chestFurnace;

        return false;
    }

    private static void refreshChestPositions(
            MinecraftClient client,
            Vec3d camera,
            double maxDistance
    ) {
        long now = System.currentTimeMillis();

        if (now - lastChestScan < 1000L) {
            return;
        }

        lastChestScan = now;
        CHEST_POSITIONS.clear();

        int centerX = client.player.getChunkPos().x;
        int centerZ = client.player.getChunkPos().z;

        int radius = (int) Math.ceil(maxDistance / 16.0);

        var chunkManager = client.world.getChunkManager();

        for (int cx = centerX - radius;
             cx <= centerX + radius; cx++) {

            for (int cz = centerZ - radius;
                 cz <= centerZ + radius; cz++) {

                if (!chunkManager.isChunkLoaded(cx, cz)) {
                    continue;
                }

                WorldChunk chunk =
                    chunkManager.getWorldChunk(cx, cz);

                if (chunk == null) {
                    continue;
                }

                for (var blockEntity :
                        chunk.getBlockEntities().values()) {

                    var state = blockEntity.getCachedState();

                    if (!isContainerEnabled(state)) {
                        continue;
                    }

                    BlockPos pos = blockEntity.getPos();

                    double dx = pos.getX() + 0.5 - camera.x;
                    double dy = pos.getY() + 0.5 - camera.y;
                    double dz = pos.getZ() + 0.5 - camera.z;

                    if (dx * dx + dy * dy + dz * dz
                            <= maxDistance * maxDistance) {

                        CHEST_POSITIONS.add(pos.toImmutable());
                    }
                }
            }
        }
    }

    // Reset gradual scanning state
    private static void resetChunkFinderQueue() {

        CHUNK_FINDER_QUEUE.clear();

        chunkFinderIndex = 0;

        lastChunkFinderCenterX = Integer.MIN_VALUE;
        lastChunkFinderCenterZ = Integer.MIN_VALUE;
        lastChunkFinderRadius = -1;

        lastChunkFinderWorld = null;
    }

    // Build the list of chunks to scan
    private static void rebuildChunkFinderQueue(
            MinecraftClient client,
            int centerX,
            int centerZ,
            int radius
    ) {
        CHUNK_FINDER_QUEUE.clear();

        for (int cx = centerX - radius;
             cx <= centerX + radius; cx++) {

            for (int cz = centerZ - radius;
                 cz <= centerZ + radius; cz++) {

                CHUNK_FINDER_QUEUE.add(
                    new ChunkPos(cx, cz)
                );
            }
        }

        chunkFinderIndex = 0;

        lastChunkFinderCenterX = centerX;
        lastChunkFinderCenterZ = centerZ;
        lastChunkFinderRadius = radius;

        lastChunkFinderWorld = client.world;
    }

    // Scan only one chunk per render frame
    private static void refreshChunkFinder(
            MinecraftClient client,
            double maxDistance
    ) {
        int centerX = client.player.getChunkPos().x;
        int centerZ = client.player.getChunkPos().z;

        int radius = (int) Math.ceil(maxDistance / 16.0);

        boolean needsRebuild =
            CHUNK_FINDER_QUEUE.isEmpty()
            || centerX != lastChunkFinderCenterX
            || centerZ != lastChunkFinderCenterZ
            || radius != lastChunkFinderRadius
            || client.world != lastChunkFinderWorld;

        if (needsRebuild) {

            rebuildChunkFinderQueue(
                client,
                centerX,
                centerZ,
                radius
            );
        }

        // Finished one complete cycle
        if (chunkFinderIndex >= CHUNK_FINDER_QUEUE.size()) {

            rebuildChunkFinderQueue(
                client,
                centerX,
                centerZ,
                radius
            );
        }

        if (CHUNK_FINDER_QUEUE.isEmpty()) {
            return;
        }

        // Take only one chunk this frame
        ChunkPos pos =
            CHUNK_FINDER_QUEUE.get(chunkFinderIndex);

        chunkFinderIndex++;

        var chunkManager = client.world.getChunkManager();

        if (!chunkManager.isChunkLoaded(pos.x, pos.z)) {
            return;
        }

        WorldChunk chunk =
            chunkManager.getWorldChunk(pos.x, pos.z);

        if (chunk != null) {
            ChunkFinder.scan(chunk);
        }
    }

    private static int clampColor(int value) {
        return Math.max(0, Math.min(255, value));
    }

    // Draw Chunk Finder count label
    private static void renderChunkLabel(
            MinecraftClient client,
            VertexConsumerProvider consumers,
            MatrixStack matrices,
            double x,
            double y,
            double z,
            int count
    ) {
        String text = String.valueOf(count);

        TextRenderer textRenderer = client.textRenderer;

        matrices.push();

        matrices.translate(x, y, z);

        matrices.multiply(
            client.gameRenderer.getCamera().getRotation()
        );

        matrices.scale(-0.025f, -0.025f, 0.025f);

        float textX =
            -textRenderer.getWidth(text) / 2.0f;

        textRenderer.draw(
            text,
            textX,
            0,
            0xFFFFFFFF,
            true,
            matrices.peek().getPositionMatrix(),
            consumers,
            TextRenderer.TextLayerType.SEE_THROUGH,
            0x80000000,
            15728880
        );

        matrices.pop();
    }

    private static void render(WorldRenderContext context) {

        MinecraftClient client = MinecraftClient.getInstance();

        if (client.world == null || client.player == null) {
            return;
        }

        boolean showEntities = TestDonSettings.entities;
        boolean showChests = TestDonSettings.chests;
        boolean showSounds = TestDonSettings.sounds;
        boolean showChunkFinder = TestDonSettings.chunkFinder;

        if (!showEntities && !showChests
                && !showSounds && !showChunkFinder) {
            return;
        }

        MatrixStack matrices = context.matrices();
        VertexConsumerProvider consumers = context.consumers();

        if (matrices == null || consumers == null) {
            return;
        }

        Vec3d camera =
            client.gameRenderer.getCamera().getCameraPos();

        double maxDistance =
            client.options.getViewDistance().getValue() * 16.0;

        if (showChests) {
            refreshChestPositions(client, camera, maxDistance);
        } else {
            CHEST_POSITIONS.clear();
        }

        if (showChunkFinder) {

            refreshChunkFinder(client, maxDistance);

        } else {

            ChunkFinder.clear();
            resetChunkFinderQueue();
        }

        VertexConsumer vertex =
            consumers.getBuffer(THROUGH_WALLS_LAYER);

        matrices.push();
        matrices.translate(-camera.x, -camera.y, -camera.z);

        MatrixStack.Entry entry = matrices.peek();

        // Entity ESP
        if (showEntities) {

            for (Entity entity : client.world.getEntities()) {

                if (entity == client.player || entity.isRemoved()) {
                    continue;
                }

                double dx = entity.getX() - camera.x;
                double dy = entity.getY() - camera.y;
                double dz = entity.getZ() - camera.z;

                if (dx * dx + dy * dy + dz * dz
                        > maxDistance * maxDistance) {
                    continue;
                }

                var box = entity.getBoundingBox();

                drawBox(
                    vertex, entry,
                    (float) box.minX,
                    (float) box.minY,
                    (float) box.minZ,
                    (float) box.maxX,
                    (float) box.maxY,
                    (float) box.maxZ,
                    150
                );
            }
        }

        // Chest ESP - RGB Color
        if (showChests) {

            int red = clampColor(TestDonSettings.chestRed);
            int green = clampColor(TestDonSettings.chestGreen);
            int blue = clampColor(TestDonSettings.chestBlue);
            int alpha = clampColor(TestDonSettings.chestOpacity);

            if (TestDonSettings.chestBox) {

                for (BlockPos pos : CHEST_POSITIONS) {

                    drawColoredBox(
                        vertex, entry,
                        pos.getX(),
                        pos.getY(),
                        pos.getZ(),
                        pos.getX() + 1,
                        pos.getY() + 1,
                        pos.getZ() + 1,
                        red, green, blue, alpha
                    );
                }
            }
        }

        // Sound markers
        if (showSounds) {

            for (SoundMarkers.Marker marker :
                    SoundMarkers.snapshot()) {

                float x = (float) marker.x();
                float y = (float) marker.y();
                float z = (float) marker.z();

                float size = 0.2f;

                drawBox(
                    vertex, entry,
                    x - size, y - size, z - size,
                    x + size, y + size, z + size,
                    90
                );
            }
        }

        // Chunk Finder
        if (showChunkFinder) {

            Map<Long, ChunkFinder.ChunkData> results =
                ChunkFinder.snapshotDetails();

            double markerY = client.player.getY();

            for (Map.Entry<Long, ChunkFinder.ChunkData> result :
                    results.entrySet()) {

                long key = result.getKey();

                ChunkFinder.ChunkData data = result.getValue();

                ChunkPos pos = new ChunkPos(
                    (int) (key & 0xFFFFFFFFL),
                    (int) (key >> 32)
                );

                double chunkCenterX = pos.getStartX() + 8.0;
                double chunkCenterZ = pos.getStartZ() + 8.0;

                double dx = chunkCenterX - camera.x;
                double dz = chunkCenterZ - camera.z;

                if (dx * dx + dz * dz
                        > maxDistance * maxDistance) {
                    continue;
                }

                boolean hasStorage = data.storage() > 0;
                boolean hasMachines = data.machines() > 0;
                boolean hasRedstone = data.redstone() > 0;

                int types = 0;

                if (hasStorage) types++;
                if (hasMachines) types++;
                if (hasRedstone) types++;

                int red;
                int green;
                int blue;

                if (types > 1) {

                    red = 255;
                    green = 220;
                    blue = 0;

                } else if (hasRedstone) {

                    red = 190;
                    green = 40;
                    blue = 255;

                } else if (hasStorage) {

                    red = 40;
                    green = 170;
                    blue = 255;

                } else {

                    red = 255;
                    green = 125;
                    blue = 25;
                }

                int alpha = Math.min(
                    180,
                    65 + data.total() * 3
                );

                drawColoredBox(
                    vertex,
                    entry,
                    pos.getStartX(),
                    (float) markerY,
                    pos.getStartZ(),
                    pos.getStartX() + 16,
                    (float) markerY + 0.08f,
                    pos.getStartZ() + 16,
                    red,
                    green,
                    blue,
                    alpha
                );

                renderChunkLabel(
                    client,
                    consumers,
                    matrices,
                    chunkCenterX,
                    markerY + 0.6,
                    chunkCenterZ,
                    data.total()
                );
            }
        }

        matrices.pop();
    }

    // Original box drawing - other ESP modules
    private static void drawBox(
        VertexConsumer v,
        MatrixStack.Entry m,
        float x1, float y1, float z1,
        float x2, float y2, float z2,
        int alpha
    ) {

        quad(v, m,
            x1,y1,z2, x2,y1,z2,
            x2,y2,z2, x1,y2,z2, alpha);

        quad(v, m,
            x2,y1,z1, x1,y1,z1,
            x1,y2,z1, x2,y2,z1, alpha);

        quad(v, m,
            x1,y1,z1, x1,y1,z2,
            x1,y2,z2, x1,y2,z1, alpha);

        quad(v, m,
            x2,y1,z2, x2,y1,z1,
            x2,y2,z1, x2,y2,z2, alpha);

        quad(v, m,
            x1,y2,z2, x2,y2,z2,
            x2,y2,z1, x1,y2,z1, alpha);

        quad(v, m,
            x1,y1,z1, x2,y1,z1,
            x2,y1,z2, x1,y1,z2, alpha);
    }

    // Colored box drawing - Chest ESP and Chunk Finder
    private static void drawColoredBox(
        VertexConsumer v,
        MatrixStack.Entry m,
        float x1, float y1, float z1,
        float x2, float y2, float z2,
        int red, int green, int blue, int alpha
    ) {

        coloredQuad(v, m,
            x1,y1,z2, x2,y1,z2,
            x2,y2,z2, x1,y2,z2,
            red, green, blue, alpha);

        coloredQuad(v, m,
            x2,y1,z1, x1,y1,z1,
            x1,y2,z1, x2,y2,z1,
            red, green, blue, alpha);

        coloredQuad(v, m,
            x1,y1,z1, x1,y1,z2,
            x1,y2,z2, x1,y2,z1,
            red, green, blue, alpha);

        coloredQuad(v, m,
            x2,y1,z2, x2,y1,z1,
            x2,y2,z1, x2,y2,z2,
            red, green, blue, alpha);

        coloredQuad(v, m,
            x1,y2,z2, x2,y2,z2,
            x2,y2,z1, x1,y2,z1,
            red, green, blue, alpha);

        coloredQuad(v, m,
            x1,y1,z1, x2,y1,z1,
            x2,y1,z2, x1,y1,z2,
            red, green, blue, alpha);
    }

    private static void quad(
        VertexConsumer v,
        MatrixStack.Entry m,
        float x1, float y1, float z1,
        float x2, float y2, float z2,
        float x3, float y3, float z3,
        float x4, float y4, float z4,
        int alpha
    ) {

        v.vertex(m, x1, y1, z1).color(255, 0, 0, alpha);
        v.vertex(m, x2, y2, z2).color(255, 0, 0, alpha);
        v.vertex(m, x3, y3, z3).color(255, 0, 0, alpha);
        v.vertex(m, x4, y4, z4).color(255, 0, 0, alpha);
    }

    private static void coloredQuad(
        VertexConsumer v,
        MatrixStack.Entry m,
        float x1, float y1, float z1,
        float x2, float y2, float z2,
        float x3, float y3, float z3,
        float x4, float y4, float z4,
        int red, int green, int blue, int alpha
    ) {

        v.vertex(m, x1, y1, z1).color(red, green, blue, alpha);
        v.vertex(m, x2, y2, z2).color(red, green, blue, alpha);
        v.vertex(m, x3, y3, z3).color(red, green, blue, alpha);
        v.vertex(m, x4, y4, z4).color(red, green, blue, alpha);
    }
                }
