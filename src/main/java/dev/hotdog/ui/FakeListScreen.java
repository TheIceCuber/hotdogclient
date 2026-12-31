package dev.hotdog.ui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.hotdog.Config;
import dev.hotdog.HotdogClient;
import dev.hotdog.HudId;
import dev.hotdog.core.Presets;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/** Type your own lines on the left, borrow from presets on the right. */
public final class FakeListScreen extends ThemedScreen {
    private static final int STEP = 14;
    private static int pack;
    private int mine;
    private int theirs;
    private String typing = "";
    private EditBox entry;

    public FakeListScreen() {
        super("Fake cheat list");
    }

    private int half() { return (panelWidth - 24) / 2; }
    private int rows() { return (panelHeight - 112) / STEP; }

    @Override
    protected void build() {
        Config c = HotdogClient.config;
        int x = left + 8, w = half(), right = x + w + 8, y = top + 28;

        note(x, y, "Heading");
        EditBox heading = new EditBox(font, x + 46, y - 4, w - 46, 16, Component.literal("Heading"));
        heading.setMaxLength(40);
        heading.setValue(c.fakeHeading);
        heading.setResponder(value -> c.fakeHeading = value);
        addRenderableWidget(heading);

        entry = new EditBox(font, x, y + 16, w - 40, 16, Component.literal("New line"));
        entry.setMaxLength(40);
        entry.setValue(typing);
        entry.setResponder(value -> typing = value);
        addRenderableWidget(entry);
        button(x + w - 38, y + 16, 38, "Add", this::addTyped);

        mine = Math.clamp(mine, 0, Math.max(0, c.fakeLines.size() - rows()));
        note(x, y + 38, "Yours (" + c.fakeLines.size() + "), click to remove");
        for (int i = mine; i < Math.min(c.fakeLines.size(), mine + rows()); i++) {
            int index = i;
            add(Style.ROW, x, y + 50 + (i - mine) * STEP, w, 13, () -> c.fakeLines.get(index), null,
                () -> c.fakeLines.remove(index));
        }

        Presets.Pack shown = Presets.PACKS.get(pack);
        button(right, y - 4, w, shown.name() + " preset  (next >)", () -> {
            pack = (pack + 1) % Presets.PACKS.size();
            theirs = 0;
        });
        button(right, y + 16, w / 2 - 2, "Use all", () -> {
            c.fakeHeading = shown.heading();
            c.fakeLines.clear();
            c.fakeLines.addAll(shown.lines());
        });
        button(right + w / 2 + 2, y + 16, w / 2 - 2, "Add all", () -> shown.lines().forEach(this::addLine));
        theirs = Math.clamp(theirs, 0, Math.max(0, shown.lines().size() - rows()));
        note(right, y + 38, "Click one to add it");
        for (int i = theirs; i < Math.min(shown.lines().size(), theirs + rows()); i++) {
            String line = shown.lines().get(i);
            add(Style.ROW, right, y + 50 + (i - theirs) * STEP, w, 13,
                () -> (c.fakeLines.contains(line) ? "§9+ " : "") + line, null, () -> addLine(line));
        }

        int bottom = top + panelHeight - 22;
        add(Style.TOGGLE, x, bottom, 72, 16, () -> "Show it", () -> c.fakeHud, () -> c.fakeHud = !c.fakeHud);
        button(x + 76, bottom, Math.min(70, w - 76), "Clear all", c.fakeLines::clear);
        button(right, bottom, Math.min(100, w - 54), "Colour / corner", () -> openScreen(new StyleScreen(HudId.FAKE, this)));
        button(left + panelWidth - 58, bottom, 50, "Done", this::onClose);
    }

    private void addTyped() {
        addLine(typing.strip());
        typing = "";
        mine = Integer.MAX_VALUE;
    }

    /** Enter adds the line and keeps the box ready for the next one. */
    @Override
    public boolean keyPressed(KeyEvent event) {
        if (entry != null && entry.isFocused()
                && (event.key() == InputConstants.KEY_RETURN || event.key() == InputConstants.KEY_NUMPADENTER)) {
            addTyped();
            HotdogClient.config.save();
            refresh();
            setFocused(entry);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        openScreen(new MenuScreen());
    }

    private void addLine(String line) {
        Config c = HotdogClient.config;
        if (!line.isBlank() && !c.fakeLines.contains(line) && c.fakeLines.size() < 30) c.fakeLines.add(line);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (mouseX < left + panelWidth / 2.0) mine -= (int) Math.signum(vertical);
        else theirs -= (int) Math.signum(vertical);
        refresh();
        return true;
    }
}
