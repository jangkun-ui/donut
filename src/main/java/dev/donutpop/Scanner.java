package dev.donutpop;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.EnchantingTableBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Reads chunks the server already sent. Runs on the client thread only. */
public final class Scanner {
    private static final Logger LOG = LoggerFactory.getLogger("donutpop");

    public final Map<Long, Find> bases = new HashMap<>();
    public final Map<Long, Find> chunks = new HashMap<>();
    private final Set<String> announced = new HashSet<>();
    private final Config config;
    private ClientLevel world;
    private int cursor;

    public Scanner(Config config) { this.config = config; }

    public void clear() {
        bases.clear();
        chunks.clear();
        announced.clear();
        cursor = 0;
    }

    public void tick(Minecraft client) {
        if (client.level != world) {
            world = client.level;
            clear();
        }
        if (world == null || client.player == null) return;
        if (!config.baseFinder && !config.chunkFinder) return;

        int radius = Math.clamp(client.options.renderDistance().get(), 2, Config.MAX_RADIUS);
        int side = radius * 2 + 1;
        ChunkPos center = client.player.chunkPosition();

        for (int i = 0; i < config.chunksPerTick; i++) {
            int index = Math.floorMod(cursor++, side * side);
            int cx = center.x() + index % side - radius;
            int cz = center.z() + index / side - radius;
            ChunkAccess chunk = world.getChunkSource().getChunk(cx, cz, ChunkStatus.FULL, false);
            if (!(chunk instanceof LevelChunk loaded)) continue;
            if (config.baseFinder) scanStorage(client, loaded, cx, cz);
            if (config.chunkFinder) scanTraces(client, loaded, cx, cz);
        }
    }

    private void scanStorage(Minecraft client, LevelChunk chunk, int cx, int cz) {
        int[] counts = new int[Scoring.Storage.values().length];
        long ySum = 0;
        int total = 0;
        for (BlockEntity entity : chunk.getBlockEntities().values()) {
            Scoring.Storage kind = classify(entity);
            if (kind == null) continue;
            counts[kind.ordinal()]++;
            ySum += entity.getBlockPos().getY();
            total++;
        }
        int score = Scoring.baseScore(counts);
        int y = total == 0 ? 0 : (int) (ySum / total);
        record(client, bases, "base", cx, cz, y, score, config.baseThreshold,
                describe(Scoring.Storage.values(), counts));
    }

    private static Scoring.Storage classify(BlockEntity e) {
        if (e instanceof ShulkerBoxBlockEntity) return Scoring.Storage.SHULKER;
        if (e instanceof BeaconBlockEntity) return Scoring.Storage.BEACON;
        if (e instanceof EnderChestBlockEntity) return Scoring.Storage.ENDER_CHEST;
        if (e instanceof EnchantingTableBlockEntity) return Scoring.Storage.ENCHANTING_TABLE;
        if (e instanceof SpawnerBlockEntity) return Scoring.Storage.SPAWNER;
        if (e instanceof HopperBlockEntity) return Scoring.Storage.HOPPER;
        if (e instanceof BrewingStandBlockEntity) return Scoring.Storage.BREWING_STAND;
        if (e instanceof AbstractFurnaceBlockEntity) return Scoring.Storage.FURNACE;
        if (e instanceof DispenserBlockEntity) return Scoring.Storage.DROPPER_DISPENSER;
        if (e instanceof ChestBlockEntity) return Scoring.Storage.CHEST;
        if (e instanceof BarrelBlockEntity) return Scoring.Storage.BARREL;
        return null;
    }

    private static Scoring.Trace classify(BlockState s) {
        if (s.is(Blocks.DEEPSLATE)) {
            return s.getValue(RotatedPillarBlock.AXIS) != Direction.Axis.Y ? Scoring.Trace.ROTATED_DEEPSLATE : null;
        }
        if (s.is(Blocks.NETHER_PORTAL)) return Scoring.Trace.NETHER_PORTAL;
        if (s.is(Blocks.SLIME_BLOCK) || s.is(Blocks.HONEY_BLOCK)) return Scoring.Trace.SLIME_HONEY;
        if (s.is(Blocks.REPEATER) || s.is(Blocks.COMPARATOR) || s.is(Blocks.OBSERVER)) {
            return Scoring.Trace.REDSTONE_PARTS;
        }
        if (s.is(Blocks.COBBLED_DEEPSLATE)) return Scoring.Trace.COBBLED_DEEPSLATE;
        if (s.is(Blocks.AMETHYST_CLUSTER)) return Scoring.Trace.AMETHYST_CLUSTER;
        return null;
    }

    private void scanTraces(Minecraft client, LevelChunk chunk, int cx, int cz) {
        int[] counts = new int[Scoring.Trace.values().length];
        long ySum = 0;
        int total = 0;
        LevelChunkSection[] sections = chunk.getSections();
        for (int i = 0; i < sections.length; i++) {
            LevelChunkSection section = sections[i];
            if (section.hasOnlyAir()) continue;
            // Palette check first so plain terrain sections cost almost nothing.
            if (!section.getStates().maybeHas(s -> classify(s) != null)) continue;
            int baseY = chunk.getMinY() + i * 16;
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        Scoring.Trace trace = classify(section.getBlockState(x, y, z));
                        if (trace == null) continue;
                        counts[trace.ordinal()]++;
                        ySum += baseY + y;
                        total++;
                    }
                }
            }
        }
        int score = Scoring.chunkScore(counts);
        int y = total == 0 ? 0 : (int) (ySum / total);
        record(client, chunks, "chunk", cx, cz, y, score, config.chunkThreshold,
                describe(Scoring.Trace.values(), counts));
    }

    private static String describe(Enum<?>[] kinds, int[] counts) {
        StringBuilder out = new StringBuilder();
        for (Enum<?> kind : kinds) {
            if (counts[kind.ordinal()] == 0) continue;
            if (!out.isEmpty()) out.append(' ');
            out.append(kind.name().toLowerCase(java.util.Locale.ROOT))
               .append('x').append(counts[kind.ordinal()]);
        }
        return out.toString();
    }

    private void record(Minecraft client, Map<Long, Find> into, String type,
                        int cx, int cz, int y, int score, int threshold, String detail) {
        long key = ChunkPos.pack(cx, cz);
        if (score < threshold) {
            into.remove(key);
            return;
        }
        if (into.size() >= Config.MAX_FINDS && !into.containsKey(key)) return;
        Find find = new Find(cx, cz, y, score, detail);
        into.put(key, find);
        if (!announced.add(type + key)) return;

        if (config.chatAlerts) {
            client.player.sendSystemMessage(Component.literal("§d✿ " + type + " §f" + find.blockX() + " "
                    + find.y() + " " + find.blockZ() + " §7(" + score + ") " + detail));
        }
        log(type, find);
    }

    private void log(String type, Find f) {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("donutpop-finds.csv");
        String line = String.join(",", java.time.Instant.now().toString(),
                world.dimension().identifier().toString(), type,
                Integer.toString(f.blockX()), Integer.toString(f.y()), Integer.toString(f.blockZ()),
                Integer.toString(f.score()), f.detail()) + System.lineSeparator();
        try {
            Files.writeString(file, line, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            LOG.warn("Could not write {}", file, e);
        }
    }
}
