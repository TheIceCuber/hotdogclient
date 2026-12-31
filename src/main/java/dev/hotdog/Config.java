package dev.hotdog;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.hotdog.core.Presets;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Every toggle is its own field, so turning the whole mod off changes nothing else. */
public final class Config {
    public enum TimeMode { REAL, TICK, BOTH }

    /** Where and how one HUD element is drawn. x and y are fractions of the free screen space. */
    public static final class Position {
        public float x;
        public float y;
        public float scale = 1.5f;
        public int color;
        public boolean shadow = true;
        public boolean background;
        public boolean rainbow;

        Position() {}

        Position(float x, float y, float scale, int color) {
            this.x = x;
            this.y = y;
            this.scale = scale;
            this.color = color;
        }

        Position copy() {
            Position p = new Position(x, y, scale, color);
            p.shadow = shadow;
            p.background = background;
            p.rainbow = rainbow;
            return p;
        }
    }

    public static final int BLUE = 0xFF4DA6FF;
    public static final int ICE = 0xFF9FD4FF;
    public static final int RED = 0xFFFF5555;

    public boolean modEnabled = true;
    // Blood room (same names as Blood Timer, so old settings carry over)
    public boolean timer = true;
    public TimeMode timeMode = TimeMode.BOTH;
    public boolean hideInBoss = true;
    public boolean mageOnly = false;
    public boolean askSkip = true;
    public boolean endMessage = true;
    public boolean spawnTime = true;
    public boolean skipAlert = true;
    public int killTick = 410;
    public boolean runLog = true;
    // Lag
    public boolean lagTimer = true;
    public boolean lagEverywhere = false;
    public boolean lagMessage = true;
    public boolean lagSpike = true;
    public boolean lagSpikeEverywhere = false;
    public int lagSpikeMs = 500;
    // Secrets
    public boolean secretHud = true;
    public boolean secretHudTypes = false;
    public boolean secretHideInBoss = false;
    public boolean secretMessage = true;
    public boolean secretTeamTotal = true;
    // Fake cheat list
    public boolean fakeHud = false;
    public boolean fakeSort = true;
    public String fakeHeading = "Hotdog Client";
    public List<String> fakeLines = new ArrayList<>(Presets.PACKS.get(2).lines().subList(0, 7));

    public Position timerPos = new Position(0.01f, 0.30f, 1.5f, BLUE);
    public Position alertPos = new Position(0.50f, 0.35f, 3.0f, RED);
    public Position lagPos = new Position(0.01f, 0.45f, 1.5f, ICE);
    public Position spikePos = new Position(0.50f, 0.25f, 2.0f, RED);
    public Position secretPos = new Position(0.01f, 0.55f, 1.5f, BLUE);
    public Position fakePos = new Position(1.00f, 0.00f, 1.0f, BLUE);

    /** Saved layouts: name, then element id. */
    public Map<String, Map<String, Position>> profiles = new LinkedHashMap<>();

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static Path folder() {
        return FabricLoader.getInstance().getConfigDir().resolve("hotdogclient");
    }

    /** Brings Blood Timer's settings and run log over the first time. The old files stay. */
    private static void migrate() {
        Path old = FabricLoader.getInstance().getConfigDir().resolve("bloodtimer");
        for (String name : List.of("config.json", "runs.log")) {
            Path from = old.resolve(name);
            Path to = folder().resolve(name);
            if (!Files.exists(from) || Files.exists(to)) continue;
            try {
                Files.createDirectories(folder());
                Files.copy(from, to);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    public static Config load() {
        migrate();
        Path file = folder().resolve("config.json");
        if (!Files.exists(file)) return new Config();
        try {
            Config config = GSON.fromJson(Files.readString(file), Config.class);
            if (config == null) return new Config();
            config.repair();
            return config;
        } catch (IOException | RuntimeException e) {
            // Keep a copy of a broken file so settings are never silently lost.
            try {
                Files.copy(file, folder().resolve("config.broken.json"), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException copyFailed) {
                copyFailed.printStackTrace();
            }
            e.printStackTrace();
            return new Config();
        }
    }

    /** Fills anything missing, including colours in positions saved by Blood Timer. */
    void repair() {
        Config d = new Config();
        if (timeMode == null) timeMode = TimeMode.BOTH;
        if (fakeHeading == null) fakeHeading = d.fakeHeading;
        if (fakeLines == null) fakeLines = d.fakeLines;
        if (profiles == null) profiles = new LinkedHashMap<>();
        for (HudId id : HudId.values()) {
            Position p = id.get(this);
            if (p == null) id.set(this, id.get(d));
            else if (p.color == 0) p.color = id.get(d).color;
        }
    }

    public void saveProfile(String name) {
        Map<String, Position> layout = new LinkedHashMap<>();
        for (HudId id : HudId.values()) layout.put(id.name(), id.get(this).copy());
        profiles.put(name, layout);
    }

    public void loadProfile(String name) {
        Map<String, Position> layout = profiles.get(name);
        if (layout == null) return;
        for (HudId id : HudId.values()) {
            Position p = layout.get(id.name());
            if (p != null) id.set(this, p.copy());
        }
        repair();
    }

    public void save() {
        try {
            Files.createDirectories(folder());
            Files.writeString(folder().resolve("config.json"), GSON.toJson(this));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
