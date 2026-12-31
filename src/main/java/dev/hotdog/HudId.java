package dev.hotdog;

/** Every movable HUD element. A new feature adds one entry here and its text in Hud. */
public enum HudId {
    BLOOD("Blood timer"), ALERT("Kill alert"), LAG("Lag timer"), SPIKE("Lag spike warning"),
    SECRETS("Secret counter"), FAKE("Fake cheat list");

    public final String title;

    HudId(String title) { this.title = title; }

    public Config.Position get(Config c) {
        return switch (this) {
            case BLOOD -> c.timerPos;
            case ALERT -> c.alertPos;
            case LAG -> c.lagPos;
            case SPIKE -> c.spikePos;
            case SECRETS -> c.secretPos;
            case FAKE -> c.fakePos;
        };
    }

    public void set(Config c, Config.Position p) {
        switch (this) {
            case BLOOD -> c.timerPos = p;
            case ALERT -> c.alertPos = p;
            case LAG -> c.lagPos = p;
            case SPIKE -> c.spikePos = p;
            case SECRETS -> c.secretPos = p;
            case FAKE -> c.fakePos = p;
        }
    }

    public boolean enabled(Config c) {
        return switch (this) {
            case BLOOD -> c.timer;
            case ALERT -> c.skipAlert;
            case LAG -> c.lagTimer;
            case SPIKE -> c.lagSpike;
            case SECRETS -> c.secretHud;
            case FAKE -> c.fakeHud;
        };
    }
}
