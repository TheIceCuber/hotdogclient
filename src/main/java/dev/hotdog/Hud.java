package dev.hotdog;

import dev.hotdog.core.BloodRun;
import dev.hotdog.core.Format;
import dev.hotdog.core.RunClock;
import dev.hotdog.ui.ThemedScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class Hud {
    private static final int LINE_HEIGHT = 10;
    private static final int WHITE = 0xFFFFFFFF;

    /** label uses the element's colour; value is white. */
    public record Line(String label, String value) {
        static Line of(String label) { return new Line(label, ""); }
        String full() { return label + value; }
    }

    private Hud() {}

    public static void render(GuiGraphicsExtractor graphics) {
        Config config = HotdogClient.config;
        // Hotdog's own screens draw what they need themselves.
        if (!config.modEnabled || Minecraft.getInstance().gui.screen() instanceof ThemedScreen) return;
        long now = System.nanoTime();
        for (HudId id : HudId.values()) {
            if (!id.enabled(config)) continue;
            List<Line> lines = live(id, config, now);
            if (!lines.isEmpty()) draw(graphics, id, lines);
        }
    }

    private static List<Line> live(HudId id, Config config, long now) {
        BloodRun blood = HotdogClient.RUN;
        RunClock clock = HotdogClient.CLOCK;
        boolean bloodShown = blood.state() != BloodRun.State.IDLE
            && !(config.hideInBoss && blood.state() == BloodRun.State.BOSS)
            && !(config.mageOnly && !"Mage".equals(HotdogClient.playerClass));
        return switch (id) {
            case BLOOD -> bloodShown ? bloodLines(blood.elapsedNanos(now), blood.ticks()) : List.of();
            case ALERT -> {
                String alert = bloodShown && blood.state() == BloodRun.State.RUNNING
                    ? Format.alert(blood.ticks(), config.killTick) : null;
                yield alert == null ? List.of() : List.of(Line.of(alert));
            }
            case LAG -> clock.state() == RunClock.State.IDLE ? List.of()
                : List.of(Line.of(Format.nanos(clock.lagNanos(now))));
            case SPIKE -> {
                long gap = HotdogClient.spikeNanos(now);
                yield gap == 0 ? List.of() : List.of(Line.of("LAG " + Format.nanos(gap)));
            }
            case SECRETS -> {
                if (clock.state() == RunClock.State.IDLE || !HotdogClient.inDungeon
                        || (config.secretHideInBoss && blood.state() == BloodRun.State.BOSS)) yield List.of();
                yield secretLines(HotdogClient.SECRETS.total(), HotdogClient.SECRETS.breakdown());
            }
            case FAKE -> fakeLines();
        };
    }

    /** Stand-in text for the editor, so hidden elements can still be placed. */
    public static List<Line> sample(HudId id) {
        return switch (id) {
            case BLOOD -> bloodLines(58_400_000_000L, 1159);
            case ALERT -> List.of(Line.of("Kill Mobs!"));
            case LAG -> List.of(Line.of("3.42s"));
            case SPIKE -> List.of(Line.of("LAG 1.20s"));
            case SECRETS -> secretLines(7, "3 chest, 2 item, 1 bat, 1 essence");
            case FAKE -> fakeLines();
        };
    }

    private static List<Line> bloodLines(long nanos, int ticks) {
        Config.TimeMode mode = HotdogClient.config.timeMode;
        List<Line> lines = new ArrayList<>(2);
        if (mode != Config.TimeMode.TICK) lines.add(new Line("Blood: ", Format.nanos(nanos)));
        if (mode != Config.TimeMode.REAL) lines.add(new Line("Ticks: ", Format.ticks(ticks)));
        return lines;
    }

    private static List<Line> secretLines(int total, String breakdown) {
        List<Line> lines = new ArrayList<>(2);
        lines.add(new Line("Secrets: ", Integer.toString(total)));
        if (HotdogClient.config.secretHudTypes && !breakdown.isEmpty()) lines.add(new Line("", breakdown));
        return lines;
    }

    private static List<Line> fakeLines() {
        Config config = HotdogClient.config;
        List<String> modules = new ArrayList<>(config.fakeLines);
        modules.removeIf(String::isBlank);
        if (config.fakeSort) {
            modules.sort(Comparator.comparingInt((String s) -> Minecraft.getInstance().font.width(s)).reversed());
        }
        List<Line> lines = new ArrayList<>();
        // The heading is bold and white, so it goes in the value half.
        if (!config.fakeHeading.isBlank()) lines.add(new Line("", "§l" + config.fakeHeading));
        for (String module : modules) lines.add(Line.of(module));
        return lines;
    }

    public static int width(List<Line> lines, float scale) {
        int widest = 0;
        for (Line line : lines) widest = Math.max(widest, Minecraft.getInstance().font.width(line.full()));
        return Math.round(widest * scale);
    }

    public static int height(List<Line> lines, float scale) {
        return Math.round(lines.size() * LINE_HEIGHT * scale);
    }

    public static int screenX(Config.Position pos, List<Line> lines) {
        int free = Minecraft.getInstance().getWindow().getGuiScaledWidth() - width(lines, pos.scale);
        return Math.round(pos.x * Math.max(0, free));
    }

    public static int screenY(Config.Position pos, List<Line> lines) {
        int free = Minecraft.getInstance().getWindow().getGuiScaledHeight() - height(lines, pos.scale);
        return Math.round(pos.y * Math.max(0, free));
    }

    public static void draw(GuiGraphicsExtractor graphics, HudId id, List<Line> lines) {
        Config.Position pos = id.get(HotdogClient.config);
        var font = Minecraft.getInstance().font;
        int widest = 0;
        for (Line line : lines) widest = Math.max(widest, font.width(line.full()));
        // Text hugs whichever side of the screen the element is on.
        int align = pos.x < 0.34f ? 0 : pos.x > 0.66f ? 2 : 1;

        graphics.pose().pushMatrix();
        graphics.pose().translate(screenX(pos, lines), screenY(pos, lines));
        graphics.pose().scale(pos.scale);
        if (pos.background) graphics.fill(-2, -2, widest + 2, lines.size() * LINE_HEIGHT, 0xB0050A14);
        for (int i = 0; i < lines.size(); i++) {
            Line line = lines.get(i);
            int x = (widest - font.width(line.full())) * align / 2;
            int color = pos.rainbow ? rainbow(i) : pos.color;
            graphics.text(font, line.label(), x, i * LINE_HEIGHT, color, pos.shadow);
            graphics.text(font, line.value(), x + font.width(line.label()), i * LINE_HEIGHT, WHITE, pos.shadow);
        }
        graphics.pose().popMatrix();
    }

    private static int rainbow(int line) {
        float hue = ((System.currentTimeMillis() % 4000) / 4000f + line * 0.06f) % 1f;
        float h = hue * 6;
        int up = Math.round((h - (int) h) * 255), down = 255 - up;
        int rgb = switch ((int) h) {
            case 0 -> 0xFF0000 | up << 8;
            case 1 -> down << 16 | 0x00FF00;
            case 2 -> 0x00FF00 | up;
            case 3 -> down << 8 | 0x0000FF;
            case 4 -> up << 16 | 0x0000FF;
            default -> 0xFF0000 | down;
        };
        return 0xFF000000 | rgb;
    }
}
