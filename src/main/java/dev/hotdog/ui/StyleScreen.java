package dev.hotdog.ui;

import dev.hotdog.Config;
import dev.hotdog.HotdogClient;
import dev.hotdog.HudId;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Colour, size, look and screen position of one HUD element. */
public final class StyleScreen extends ThemedScreen {
    private static final int[] SWATCHES = {
        0xFF4DA6FF, 0xFF9FD4FF, 0xFF2F6BFF, 0xFF00E5FF, 0xFFFFFFFF, 0xFFAAAAAA, 0xFFFF5555, 0xFFFFAA00,
        0xFFFFFF55, 0xFF55FF55, 0xFFB366FF, 0xFFFF77CC,
    };
    private static final String[] SPOTS = {"TL", "Top", "TR", "Left", "Mid", "Right", "BL", "Bot", "BR"};
    private final HudId id;
    private final Screen back;

    public StyleScreen(HudId id, Screen back) {
        super(id.title);
        this.id = id;
        this.back = back;
    }

    private Config.Position pos() {
        return id.get(HotdogClient.config);
    }

    @Override
    protected void build() {
        int x = left + 10, y = top + 30;
        note(x, y, "Colour");
        for (int i = 0; i < SWATCHES.length; i++) {
            int color = SWATCHES[i];
            add(Style.PLAIN, x + (i % 6) * 22, y + 12 + (i / 6) * 18, 20, 16, () -> "", null, () -> {
                pos().color = color;
                pos().rainbow = false;
            });
        }
        note(x, y + 55, "Hex code");
        EditBox hex = new EditBox(font, x + 50, y + 51, 80, 16, Component.literal("Hex colour"));
        hex.setMaxLength(7);
        hex.setValue(String.format("#%06X", pos().color & 0xFFFFFF));
        hex.setResponder(value -> {
            String digits = value.replace("#", "");
            if (!digits.matches("[0-9a-fA-F]{6}")) return;
            pos().color = 0xFF000000 | Integer.parseInt(digits, 16);
            pos().rainbow = false;
        });
        addRenderableWidget(hex);
        add(Style.TOGGLE, x, y + 72, 130, 16, () -> "Rainbow", () -> pos().rainbow, () -> pos().rainbow = !pos().rainbow);
        add(Style.TOGGLE, x, y + 90, 130, 16, () -> "Text shadow", () -> pos().shadow, () -> pos().shadow = !pos().shadow);
        add(Style.TOGGLE, x, y + 108, 130, 16, () -> "Dark backing", () -> pos().background, () -> pos().background = !pos().background);
        add(Style.ROW, x, y + 126, 86, 16, () -> "Size " + Math.round(pos().scale * 100) + "%", null, null);
        button(x + 88, y + 126, 20, "-", () -> pos().scale = Math.clamp(pos().scale - 0.1f, 0.5f, 6f));
        button(x + 110, y + 126, 20, "+", () -> pos().scale = Math.clamp(pos().scale + 0.1f, 0.5f, 6f));

        int gx = left + panelWidth - 130;
        note(gx, y, "Snap to");
        for (int i = 0; i < 9; i++) {
            float fx = (i % 3) / 2f, fy = (i / 3) / 2f;
            button(gx + (i % 3) * 40, y + 12 + (i / 3) * 18, 38, SPOTS[i], () -> {
                pos().x = fx;
                pos().y = fy;
            });
        }
        note(gx, y + 72, "Preview");
        button(left + panelWidth - 70, top + panelHeight - 22, 60, "Done", this::onClose);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        int x = left + 10, y = top + 42;
        for (int i = 0; i < SWATCHES.length; i++) {
            int sx = x + (i % 6) * 22, sy = y + (i / 6) * 18;
            boolean picked = !pos().rainbow && pos().color == SWATCHES[i];
            box(graphics, sx, sy, 20, 16, SWATCHES[i], picked ? 0xFFFFFFFF : BORDER);
        }
        // A small map of your screen: the dot is where the element sits.
        int w = 118, h = Math.min(66, panelHeight - 144);
        int px = left + panelWidth - 130, py = top + 114;
        box(graphics, px, py, w, h, 0xFF000000, BORDER);
        int dx = px + 2 + Math.round(pos().x * (w - 10)), dy = py + 2 + Math.round(pos().y * (h - 8));
        graphics.fill(dx, dy, dx + 6, dy + 4, pos().color);
    }

    @Override
    public void onClose() {
        openScreen(back);
    }
}
