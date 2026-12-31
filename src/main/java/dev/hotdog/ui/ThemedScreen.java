package dev.hotdog.ui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.hotdog.HotdogClient;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** The blue and black look shared by every Hotdog screen. Text boxes are the game's own. */
public abstract class ThemedScreen extends Screen {
    protected static final int BACKDROP = 0xB0000000;
    protected static final int PANEL = 0xF5070B14;
    protected static final int SIDEBAR = 0xFF03060C;
    protected static final int ROW = 0xFF0E1729;
    protected static final int ROW_HOVER = 0xFF17264A;
    protected static final int BORDER = 0xFF1E3A66;
    protected static final int ACCENT = 0xFF2F8CFF;
    protected static final int ACCENT_DARK = 0xFF1B4FA8;
    protected static final int TEXT = 0xFFE8F1FF;
    protected static final int MUTED = 0xFF7F93B5;

    protected enum Style { ROW, TOGGLE, ACTION, TAB, PLAIN }

    private static final class Control {
        int x, y, w, h;
        Style style;
        Supplier<String> label;
        Supplier<Boolean> on;
        Runnable click;
    }

    private final List<Control> controls = new ArrayList<>();
    protected int left, top, panelWidth, panelHeight;

    protected ThemedScreen(String title) {
        super(Component.literal(title));
    }

    /** Adds this screen's controls; runs again after every click. */
    protected abstract void build();

    @Override
    protected final void init() {
        controls.clear();
        panelWidth = Math.min(420, width - 8);
        panelHeight = Math.min(252, height - 8);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        build();
    }

    protected void refresh() {
        rebuildWidgets();
    }

    protected void add(Style style, int x, int y, int w, int h, Supplier<String> label, Supplier<Boolean> on, Runnable click) {
        Control c = new Control();
        c.style = style;
        c.x = x;
        c.y = y;
        c.w = w;
        c.h = h;
        c.label = label;
        c.on = on;
        c.click = click;
        controls.add(c);
    }

    protected void button(int x, int y, int w, String label, Runnable click) {
        add(Style.ACTION, x, y, w, 16, () -> label, null, click);
    }

    /** Text that does nothing when clicked. */
    protected void note(int x, int y, String text) {
        add(Style.PLAIN, x, y, font.width(text), 10, () -> text, null, null);
    }

    protected void drawPanel(GuiGraphicsExtractor g) {
        g.fill(0, 0, width, height, BACKDROP);
        box(g, left, top, panelWidth, panelHeight, PANEL, BORDER);
        g.fill(left + 1, top + 1, left + panelWidth - 1, top + 22, SIDEBAR);
        g.fill(left + 1, top + 22, left + panelWidth - 1, top + 23, ACCENT);
        g.text(font, "§lHOTDOG", left + 8, top + 8, ACCENT, false);
        g.text(font, "CLIENT", left + 12 + font.width("§lHOTDOG"), top + 8, TEXT, false);
        String name = title.getString();
        g.text(font, name, left + panelWidth - 8 - font.width(name), top + 8, MUTED, false);
    }

    protected static void box(GuiGraphicsExtractor g, int x, int y, int w, int h, int fill, int border) {
        g.fill(x, y, x + w, y + h, border);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
    }

    protected void drawControls(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        for (Control c : controls) {
            boolean hover = c.click != null && inside(c, mouseX, mouseY);
            boolean on = c.on != null && c.on.get();
            String label = c.label.get();
            int textY = c.y + (c.h - 8) / 2;
            switch (c.style) {
                case PLAIN -> g.text(font, label, c.x, textY, MUTED, false);
                case ACTION -> {
                    box(g, c.x, c.y, c.w, c.h, hover ? ACCENT_DARK : ROW, hover ? ACCENT : BORDER);
                    g.centeredText(font, label, c.x + c.w / 2, textY, TEXT);
                }
                case TAB -> {
                    if (on || hover) g.fill(c.x, c.y, c.x + c.w, c.y + c.h, on ? ROW_HOVER : ROW);
                    if (on) g.fill(c.x, c.y, c.x + 2, c.y + c.h, ACCENT);
                    g.text(font, label, c.x + 8, textY, on ? TEXT : MUTED, false);
                }
                case ROW -> {
                    g.fill(c.x, c.y, c.x + c.w, c.y + c.h, hover ? ROW_HOVER : ROW);
                    g.text(font, label, c.x + 6, textY, TEXT, false);
                }
                case TOGGLE -> {
                    g.fill(c.x, c.y, c.x + c.w, c.y + c.h, hover ? ROW_HOVER : ROW);
                    g.text(font, label, c.x + 6, textY, TEXT, false);
                    int sx = c.x + c.w - 26;
                    g.fill(sx, c.y + 4, sx + 20, c.y + c.h - 4, on ? ACCENT : 0xFF000000);
                    int knob = on ? sx + 11 : sx + 1;
                    g.fill(knob, c.y + 5, knob + 8, c.y + c.h - 5, on ? TEXT : MUTED);
                }
            }
        }
    }

    private static boolean inside(Control c, double x, double y) {
        return x >= c.x && x < c.x + c.w && y >= c.y && y < c.y + c.h;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        drawPanel(graphics);
        drawControls(graphics, mouseX, mouseY);
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            for (Control c : controls) {
                if (c.click != null && inside(c, event.x(), event.y())) {
                    c.click.run();
                    HotdogClient.config.save();
                    // The click may have opened another screen.
                    if (minecraft.gui.screen() == this) refresh();
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    protected void openScreen(Screen screen) {
        minecraft.gui.setScreen(screen);
    }

    @Override
    public void removed() {
        HotdogClient.config.save();
        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
