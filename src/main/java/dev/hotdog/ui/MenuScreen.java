package dev.hotdog.ui;

import dev.hotdog.Config;
import dev.hotdog.HotdogClient;
import dev.hotdog.HudId;
import dev.hotdog.core.Format;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** The main menu: categories on the left, their settings on the right. */
public final class MenuScreen extends ThemedScreen {
    private static final String[] CATEGORIES = {"General", "Blood room", "Lag", "Secrets", "Fake cheats"};
    private static final int SIDE = 92;
    private static final int STEP = 18;
    private static int category;
    private int scroll;
    private final List<Consumer<Integer>> rows = new ArrayList<>();

    public MenuScreen() {
        super("Settings");
    }

    @Override
    protected void build() {
        for (int i = 0; i < CATEGORIES.length; i++) {
            int index = i;
            add(Style.TAB, left + 1, top + 28 + i * 20, SIDE - 1, 18, () -> CATEGORIES[index], () -> category == index, () -> {
                category = index;
                scroll = 0;
            });
        }
        rows.clear();
        Config c = HotdogClient.config;
        switch (category) {
            case 0 -> {
                toggle("Whole mod", () -> c.modEnabled, () -> c.modEnabled = !c.modEnabled);
                link("Move and resize HUD", () -> openScreen(new EditHudScreen()));
                link("HUD profiles", () -> openScreen(new ProfilesScreen()));
                for (HudId id : HudId.values()) link("Style: " + id.title, () -> openScreen(new StyleScreen(id, this)));
            }
            case 1 -> {
                toggle("Blood timer", () -> c.timer, () -> c.timer = !c.timer);
                choice(() -> "Time shown: " + switch (c.timeMode) {
                    case REAL -> "Real";
                    case TICK -> "Tick";
                    case BOTH -> "Both";
                }, () -> c.timeMode = Config.TimeMode.values()[(c.timeMode.ordinal() + 1) % 3]);
                toggle("Hide in boss", () -> c.hideInBoss, () -> c.hideInBoss = !c.hideInBoss);
                toggle("Mage only", () -> c.mageOnly, () -> c.mageOnly = !c.mageOnly);
                toggle("Kill alert", () -> c.skipAlert, () -> c.skipAlert = !c.skipAlert);
                stepper(() -> "Alert at " + Format.ticks(c.killTick), by -> c.killTick = Math.clamp(c.killTick + by * 5, 300, 600));
                toggle("Finish message", () -> c.endMessage, () -> c.endMessage = !c.endMessage);
                toggle("Spawn time in it", () -> c.spawnTime, () -> c.spawnTime = !c.spawnTime);
                toggle("Run log", () -> c.runLog, () -> c.runLog = !c.runLog);
                toggle("Ask about skip", () -> c.askSkip, () -> c.askSkip = !c.askSkip);
            }
            case 2 -> {
                toggle("Lag timer on screen", () -> c.lagTimer, () -> c.lagTimer = !c.lagTimer);
                toggle("Also count outside dungeons", () -> c.lagEverywhere, () -> {
                    c.lagEverywhere = !c.lagEverywhere;
                    if (!c.lagEverywhere) HotdogClient.stopFreeLag();
                });
                toggle("End of run message", () -> c.lagMessage, () -> c.lagMessage = !c.lagMessage);
                toggle("Lag spike warning", () -> c.lagSpike, () -> c.lagSpike = !c.lagSpike);
                toggle("Warn outside dungeons", () -> c.lagSpikeEverywhere, () -> c.lagSpikeEverywhere = !c.lagSpikeEverywhere);
                stepper(() -> "Warn after " + c.lagSpikeMs + " ms", by -> c.lagSpikeMs = Math.clamp(c.lagSpikeMs + by * 100, 200, 3000));
            }
            case 3 -> {
                toggle("Live secret counter", () -> c.secretHud, () -> c.secretHud = !c.secretHud);
                toggle("Show types on screen", () -> c.secretHudTypes, () -> c.secretHudTypes = !c.secretHudTypes);
                toggle("Hide in boss", () -> c.secretHideInBoss, () -> c.secretHideInBoss = !c.secretHideInBoss);
                toggle("End of run message", () -> c.secretMessage, () -> c.secretMessage = !c.secretMessage);
                toggle("Team total in message", () -> c.secretTeamTotal, () -> c.secretTeamTotal = !c.secretTeamTotal);
            }
            default -> {
                toggle("Fake cheat list", () -> c.fakeHud, () -> c.fakeHud = !c.fakeHud);
                toggle("Longest line first", () -> c.fakeSort, () -> c.fakeSort = !c.fakeSort);
                link("Edit heading and lines", () -> openScreen(new FakeListScreen()));
                link("Colour, size and corner", () -> openScreen(new StyleScreen(HudId.FAKE, this)));
            }
        }
        scroll = Math.clamp(scroll, 0, Math.max(0, rows.size() - visible()));
        for (int i = scroll; i < Math.min(rows.size(), scroll + visible()); i++) {
            rows.get(i).accept(top + 28 + (i - scroll) * STEP);
        }
        if (rows.size() > visible()) note(left + SIDE + 8, top + panelHeight - 11, "Scroll for more");
    }

    private int visible() {
        return (panelHeight - 40) / STEP;
    }

    private int rowX() { return left + SIDE + 8; }
    private int rowWidth() { return panelWidth - SIDE - 16; }

    private void toggle(String label, Supplier<Boolean> on, Runnable change) {
        rows.add(y -> add(Style.TOGGLE, rowX(), y, rowWidth(), 16, () -> label, on, change));
    }

    private void choice(Supplier<String> label, Runnable change) {
        rows.add(y -> add(Style.ROW, rowX(), y, rowWidth(), 16, label, null, change));
    }

    private void link(String label, Runnable open) {
        choice(() -> label + " §9>", open);
    }

    private void stepper(Supplier<String> label, Consumer<Integer> change) {
        rows.add(y -> {
            add(Style.ROW, rowX(), y, rowWidth() - 44, 16, label, null, null);
            button(rowX() + rowWidth() - 42, y, 20, "-", () -> change.accept(-1));
            button(rowX() + rowWidth() - 20, y, 20, "+", () -> change.accept(1));
        });
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        scroll -= (int) Math.signum(vertical);
        refresh();
        return true;
    }
}
