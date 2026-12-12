package dev.donutpop;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class MenuScreen extends Screen {
    private static final int W = 220;
    private static final int H = 214;
    private static final int ROW = 22;

    private record Button(Supplier<String> label, Supplier<Boolean> on, Runnable left, Runnable right) {}

    private final List<Button> buttons = new ArrayList<>();

    public MenuScreen(Config config, Scanner scanner) {
        super(Component.literal("DonutPop"));
        toggle("Chunk finder", () -> config.chunkFinder, () -> config.chunkFinder = !config.chunkFinder);
        toggle("Base finder", () -> config.baseFinder, () -> config.baseFinder = !config.baseFinder);
        toggle("Radar", () -> config.radar, () -> config.radar = !config.radar);
        toggle("Chat alerts", () -> config.chatAlerts, () -> config.chatAlerts = !config.chatAlerts);
        buttons.add(new Button(() -> "Chunk score ≥ " + config.chunkThreshold, () -> false,
                () -> config.chunkThreshold = Math.min(200, config.chunkThreshold + 2),
                () -> config.chunkThreshold = Math.max(2, config.chunkThreshold - 2)));
        buttons.add(new Button(() -> "Base score ≥ " + config.baseThreshold, () -> false,
                () -> config.baseThreshold = Math.min(500, config.baseThreshold + 5),
                () -> config.baseThreshold = Math.max(5, config.baseThreshold - 5)));
        buttons.add(new Button(() -> "Clear results", () -> false, scanner::clear, scanner::clear));
    }

    private void toggle(String name, Supplier<Boolean> state, Runnable flip) {
        buttons.add(new Button(() -> name, state, flip, flip));
    }

    private int left() { return (width - W) / 2; }
    private int top() { return (height - H) / 2; }

    @Override
    public void extractBackground(GuiGraphicsExtractor ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x66FF4FA3);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor ctx, int mouseX, int mouseY, float delta) {
        int x = left();
        int y = top();
        Theme.roundRect(ctx, x - 3, y - 3, W + 6, H + 6, Theme.BUBBLEGUM);
        Theme.roundRect(ctx, x, y, W, H, Theme.PANEL);
        Theme.roundRect(ctx, x + 6, y + 6, W - 12, 24, Theme.HOT_PINK);
        ctx.centeredText(font, "♡ ✿ DonutPop ✿ ♡", x + W / 2, y + 14, Theme.WHITE);

        for (int i = 0; i < buttons.size(); i++) {
            Button b = buttons.get(i);
            int by = y + 36 + i * ROW;
            boolean hover = hit(mouseX, mouseY, i);
            boolean on = b.on().get();
            Theme.roundRect(ctx, x + 10, by, W - 20, ROW - 4,
                    on ? Theme.HOT_PINK : hover ? Theme.LILAC : Theme.PLUM);
            ctx.text(font, b.label().get(), x + 18, by + 5, Theme.WHITE);
            if (on) ctx.text(font, "♡", x + W - 26, by + 5, Theme.WHITE);
        }
        ctx.centeredText(font, "left click +  ·  right click -",
                x + W / 2, y + H - 14, Theme.BLUSH);
    }

    private boolean hit(double mouseX, double mouseY, int index) {
        int x = left() + 10;
        int y = top() + 36 + index * ROW;
        return mouseX >= x && mouseX < x + W - 20 && mouseY >= y && mouseY < y + ROW - 4;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        for (int i = 0; i < buttons.size(); i++) {
            if (!hit(click.x(), click.y(), i)) continue;
            if (click.button() == 0) buttons.get(i).left().run();
            else if (click.button() == 1) buttons.get(i).right().run();
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
