package dev.hotdog.ui;

import dev.hotdog.Config;
import dev.hotdog.HotdogClient;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Save and swap HUD layouts: positions, sizes and colours. */
public final class ProfilesScreen extends ThemedScreen {
    private static final int MAX = 8;
    private String name = "";

    public ProfilesScreen() {
        super("HUD profiles");
    }

    @Override
    protected void build() {
        Config c = HotdogClient.config;
        int x = left + 10, w = panelWidth - 20, y = top + 30;
        EditBox box = new EditBox(font, x, y, w - 130, 16, Component.literal("Profile name"));
        box.setMaxLength(24);
        box.setValue(name);
        box.setResponder(value -> name = value);
        addRenderableWidget(box);
        button(x + w - 124, y, 124, "Save current layout", () -> {
            String chosen = name.strip();
            if (chosen.isEmpty()) chosen = "Profile " + (c.profiles.size() + 1);
            if (c.profiles.size() < MAX || c.profiles.containsKey(chosen)) c.saveProfile(chosen);
            name = "";
        });
        List<String> names = new ArrayList<>(c.profiles.keySet());
        if (names.isEmpty()) note(x, y + 28, "No profiles yet. Type a name and save.");
        for (int i = 0; i < names.size(); i++) {
            String profile = names.get(i);
            int row = y + 24 + i * 18;
            add(Style.ROW, x, row, w - 96, 16, () -> profile, null, null);
            button(x + w - 92, row, 44, "Load", () -> c.loadProfile(profile));
            button(x + w - 44, row, 44, "Delete", () -> c.profiles.remove(profile));
        }
        button(left + panelWidth - 70, top + panelHeight - 22, 60, "Done", this::onClose);
    }

    @Override
    public void onClose() {
        openScreen(new MenuScreen());
    }
}
