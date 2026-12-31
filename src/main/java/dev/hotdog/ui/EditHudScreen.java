package dev.hotdog.ui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.hotdog.Config;
import dev.hotdog.HotdogClient;
import dev.hotdog.Hud;
import dev.hotdog.HudId;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;

import java.util.List;

/** Drag to move, scroll to resize, right click for colour and more. */
public final class EditHudScreen extends ThemedScreen {
    private HudId dragging;
    private double grabX;
    private double grabY;

    public EditHudScreen() {
        super("Move HUD");
    }

    @Override
    protected void build() {
        button(width / 2 - 105, height - 24, 100, "Reset positions", () -> {
            Config d = new Config();
            for (HudId id : HudId.values()) {
                Config.Position pos = id.get(HotdogClient.config);
                Config.Position fresh = id.get(d);
                pos.x = fresh.x;
                pos.y = fresh.y;
                pos.scale = fresh.scale;
            }
        });
        button(width / 2 + 5, height - 24, 100, "Done", this::onClose);
    }

    private HudId at(double x, double y) {
        HudId[] ids = HudId.values();
        for (int i = ids.length - 1; i >= 0; i--) {
            if (!ids[i].enabled(HotdogClient.config)) continue;
            Config.Position pos = ids[i].get(HotdogClient.config);
            List<Hud.Line> lines = Hud.sample(ids[i]);
            int l = Hud.screenX(pos, lines), t = Hud.screenY(pos, lines);
            if (x >= l && x <= l + Hud.width(lines, pos.scale) && y >= t && y <= t + Hud.height(lines, pos.scale)) return ids[i];
        }
        return null;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, width, height, 0x60000000);
        for (HudId id : HudId.values()) {
            if (!id.enabled(HotdogClient.config)) continue;
            Config.Position pos = id.get(HotdogClient.config);
            List<Hud.Line> lines = Hud.sample(id);
            if (lines.isEmpty()) continue;
            int l = Hud.screenX(pos, lines), t = Hud.screenY(pos, lines);
            graphics.fill(l - 2, t - 2, l + Hud.width(lines, pos.scale) + 2, t + Hud.height(lines, pos.scale) + 2, 0x402F8CFF);
            Hud.draw(graphics, id, lines);
        }
        HudId hovered = at(mouseX, mouseY);
        graphics.centeredText(font, "Drag to move, scroll to resize, right click for colour", width / 2, height - 46, TEXT);
        if (hovered != null) graphics.centeredText(font, hovered.title, width / 2, height - 35, ACCENT);
        drawControls(graphics, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        HudId id = at(event.x(), event.y());
        if (id == null) return false;
        if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
            openScreen(new StyleScreen(id, this));
            return true;
        }
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;
        dragging = id;
        Config.Position pos = id.get(HotdogClient.config);
        grabX = event.x() - Hud.screenX(pos, Hud.sample(id));
        grabY = event.y() - Hud.screenY(pos, Hud.sample(id));
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (dragging == null) return super.mouseDragged(event, dragX, dragY);
        Config.Position pos = dragging.get(HotdogClient.config);
        List<Hud.Line> lines = Hud.sample(dragging);
        int freeX = Math.max(1, width - Hud.width(lines, pos.scale));
        int freeY = Math.max(1, height - Hud.height(lines, pos.scale));
        pos.x = (float) Math.clamp((event.x() - grabX) / freeX, 0, 1);
        pos.y = (float) Math.clamp((event.y() - grabY) / freeY, 0, 1);
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = null;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        HudId id = at(mouseX, mouseY);
        if (id == null) return false;
        Config.Position pos = id.get(HotdogClient.config);
        pos.scale = (float) Math.clamp(pos.scale + Math.signum(vertical) * 0.1, 0.5, 6.0);
        return true;
    }
}
