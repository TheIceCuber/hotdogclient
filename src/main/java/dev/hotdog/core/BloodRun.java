package dev.hotdog.core;

/** Blood room state. No Minecraft code in here, so it can be tested on its own. */
public final class BloodRun {
    public enum State { IDLE, RUNNING, DONE, BOSS }
    public enum Event { NONE, STARTED, LINE, SPAWNS_DONE, FINISHED, BOSS_ENTERED }

    private static final String PREFIX = "[BOSS] The Watcher: ";
    private static final String SPAWNS_DONE = PREFIX + "That will be enough for now.";
    private static final String FINISHED = PREFIX + "You have proven yourself. You may pass.";

    private State state = State.IDLE;
    private long startNanos;
    private long endNanos;
    private int ticks;
    private long spawnNanos = -1;
    private int spawnTicks = -1;

    public void reset() {
        state = State.IDLE;
        startNanos = endNanos = 0;
        ticks = 0;
        spawnNanos = -1;
        spawnTicks = -1;
    }

    /** @param text chat line with colour codes removed */
    public Event onMessage(String text, long now) {
        // After blood, the first line from any other boss means the boss fight has started.
        if (state == State.DONE && text.startsWith("[BOSS] ") && !text.startsWith(PREFIX)) {
            enterBoss();
            return Event.BOSS_ENTERED;
        }
        if (state == State.DONE || state == State.BOSS || !text.startsWith(PREFIX)) return Event.NONE;
        if (state == State.IDLE) {
            // Never start a timer from a closing line.
            if (text.equals(FINISHED) || text.equals(SPAWNS_DONE)) return Event.NONE;
            state = State.RUNNING;
            startNanos = now;
            return Event.STARTED;
        }
        if (text.equals(FINISHED)) {
            state = State.DONE;
            endNanos = now;
            return Event.FINISHED;
        }
        if (text.equals(SPAWNS_DONE) && spawnTicks < 0) {
            spawnTicks = ticks;
            spawnNanos = now - startNanos;
            return Event.SPAWNS_DONE;
        }
        return Event.LINE;
    }

    /** Only counts once blood is finished. */
    public boolean enterBoss() {
        if (state != State.DONE) return false;
        state = State.BOSS;
        return true;
    }

    /** The clear map ends at -10 on both axes; some boss rooms are past it. */
    public static boolean outsideMap(double x, double z) {
        return x > -8 || z > -8;
    }

    public void onServerTick() {
        if (state == State.RUNNING) ticks++;
    }

    public State state() { return state; }
    public int ticks() { return ticks; }
    public boolean hasSpawnTime() { return spawnTicks >= 0; }
    public int spawnTicks() { return spawnTicks; }
    public long spawnNanos() { return spawnNanos; }

    public long elapsedNanos(long now) {
        return switch (state) {
            case IDLE -> 0;
            case RUNNING -> now - startNanos;
            case DONE, BOSS -> endNanos - startNanos;
        };
    }
}
