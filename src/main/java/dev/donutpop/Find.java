package dev.donutpop;

public record Find(int chunkX, int chunkZ, int y, int score, String detail) {
    public int blockX() { return chunkX * 16 + 8; }
    public int blockZ() { return chunkZ * 16 + 8; }
}
