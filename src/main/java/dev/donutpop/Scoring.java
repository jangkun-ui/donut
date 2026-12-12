package dev.donutpop;

/** Pure scoring and map math, no Minecraft types. */
public final class Scoring {
    private Scoring() {}

    public enum Storage {
        SHULKER(10, 54), BEACON(10, 4), ENDER_CHEST(6, 4), ENCHANTING_TABLE(5, 2),
        SPAWNER(4, 64), HOPPER(3, 40), BREWING_STAND(2, 8), FURNACE(2, 16),
        DROPPER_DISPENSER(1, 16), CHEST(1, 64), BARREL(1, 32);

        final int weight;
        final int cap; // highest count that still adds score
        Storage(int weight, int cap) { this.weight = weight; this.cap = cap; }
    }

    public enum Trace {
        ROTATED_DEEPSLATE(4, 16), NETHER_PORTAL(2, 6), SLIME_HONEY(3, 10),
        REDSTONE_PARTS(2, 16), COBBLED_DEEPSLATE(1, 12), AMETHYST_CLUSTER(1, 8);

        final int weight;
        final int cap;
        Trace(int weight, int cap) { this.weight = weight; this.cap = cap; }
    }

    public static int baseScore(int[] counts) {
        int score = 0;
        for (Storage s : Storage.values()) score += s.weight * Math.min(counts[s.ordinal()], s.cap);
        return score;
    }

    public static int chunkScore(int[] counts) {
        int score = 0;
        for (Trace t : Trace.values()) score += t.weight * Math.min(counts[t.ordinal()], t.cap);
        return score;
    }

    /** Minecraft axes: +X east, +Z south. */
    public static String compass(double dx, double dz) {
        String[] names = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
        double degrees = Math.toDegrees(Math.atan2(dx, -dz));
        return names[Math.floorMod((int) Math.round(degrees / 45.0), 8)];
    }
}
