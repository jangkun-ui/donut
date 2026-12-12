package dev.donutpop;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** ARGB palette and rounded shapes. */
public final class Theme {
    private Theme() {}

    public static final int HOT_PINK = 0xFFFF4FA3;
    public static final int BUBBLEGUM = 0xFFFF9ECF;
    public static final int BLUSH = 0xFFFFE3F1;
    public static final int LILAC = 0xFFC9A7FF;
    public static final int PLUM = 0xFF5A1E45;
    public static final int PANEL = 0xE62B1022;
    public static final int WHITE = 0xFFFFFFFF;

    public static void roundRect(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x + 3, y, x + w - 3, y + 1, color);
        ctx.fill(x + 1, y + 1, x + w - 1, y + 3, color);
        ctx.fill(x, y + 3, x + w, y + h - 3, color);
        ctx.fill(x + 1, y + h - 3, x + w - 1, y + h - 1, color);
        ctx.fill(x + 3, y + h - 1, x + w - 3, y + h, color);
    }
}
