package dev.donutpop;

import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class Hud {
    private static final int SIZE = 110;
    private static final int RANGE_CHUNKS = 27;
    private static final int CELL = 2;

    private final Config config;
    private final Scanner scanner;

    public Hud(Config config, Scanner scanner) {
        this.config = config;
        this.scanner = scanner;
    }

    public void render(GuiGraphicsExtractor ctx) {
        Minecraft client = Minecraft.getInstance();
        if (!config.radar || client.player == null) return;

        int left = client.getWindow().getGuiScaledWidth() - SIZE - 8;
        int top = 8;
        Theme.roundRect(ctx, left - 2, top - 2, SIZE + 4, SIZE + 4, Theme.HOT_PINK);
        Theme.roundRect(ctx, left, top, SIZE, SIZE, Theme.PANEL);
        ctx.text(client.font, "N", left + SIZE / 2 - 2, top + 3, Theme.BLUSH);

        int cx = left + SIZE / 2;
        int cy = top + SIZE / 2;
        double px = client.player.getX();
        double pz = client.player.getZ();
        if (config.chunkFinder) plot(ctx, scanner.chunks.values(), cx, cy, px, pz, Theme.LILAC);
        if (config.baseFinder) plot(ctx, scanner.bases.values(), cx, cy, px, pz, Theme.HOT_PINK);

        // North-up map; yaw 0 faces +Z (down on screen).
        double yaw = Math.toRadians(client.player.getYRot());
        for (int i = 2; i <= 8; i += 2) {
            int x = cx + (int) Math.round(-Math.sin(yaw) * i);
            int y = cy + (int) Math.round(Math.cos(yaw) * i);
            ctx.fill(x, y, x + 1, y + 1, Theme.BUBBLEGUM);
        }
        ctx.fill(cx - 1, cy - 1, cx + 2, cy + 2, Theme.WHITE);

        if (!config.baseFinder) return;
        List<Find> nearest = scanner.bases.values().stream()
                .sorted(Comparator.comparingDouble(f -> Math.hypot(f.blockX() - px, f.blockZ() - pz)))
                .limit(5)
                .toList();
        int row = top + SIZE + 6;
        for (Find f : nearest) {
            double dx = f.blockX() - px;
            double dz = f.blockZ() - pz;
            String text = "✿ " + f.blockX() + " " + f.y() + " " + f.blockZ() + "  "
                    + (int) Math.hypot(dx, dz) + "m " + Scoring.compass(dx, dz);
            int x = client.getWindow().getGuiScaledWidth() - client.font.width(text) - 8;
            ctx.text(client.font, text, x, row, Theme.BLUSH);
            row += 10;
        }
    }

    private static void plot(GuiGraphicsExtractor ctx, Iterable<Find> finds, int cx, int cy,
                             double px, double pz, int color) {
        for (Find f : finds) {
            int dx = (int) Math.floor((f.blockX() - px) / 16.0);
            int dz = (int) Math.floor((f.blockZ() - pz) / 16.0);
            if (Math.abs(dx) > RANGE_CHUNKS - 1 || Math.abs(dz) > RANGE_CHUNKS - 1) continue;
            ctx.fill(cx + dx * CELL, cy + dz * CELL, cx + dx * CELL + CELL, cy + dz * CELL + CELL, color);
        }
    }
}
