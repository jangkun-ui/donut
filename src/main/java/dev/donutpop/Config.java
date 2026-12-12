package dev.donutpop;

/** Runtime settings. Score weights are uncalibrated starting values. */
public final class Config {
    public boolean chunkFinder = true;
    public boolean baseFinder = true;
    public boolean radar = true;
    public boolean chatAlerts = true;

    public int chunkThreshold = 8;
    public int baseThreshold = 20;
    public int chunksPerTick = 6;

    public static final int MAX_RADIUS = 32;
    public static final int MAX_FINDS = 4096;
}
