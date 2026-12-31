package dev.hotdog.core;

import java.util.regex.Pattern;

/** A whole dungeon run: real time, server ticks and the lag between them. No Minecraft code. */
public final class RunClock {
    public enum State { IDLE, RUNNING, DONE }
    public enum Event { NONE, STARTED, ENDED }

    public static final String START = "[NPC] Mort: Good luck.";
    private static final Pattern END = Pattern.compile("^\\s*(?:Master Mode )?(?:The )?Catacombs - (?:Entrance|Floor .{1,3})$");
    public static final long TICK_NANOS = 50_000_000L;

    private State state = State.IDLE;
    private long start;
    private long end;
    private int ticks;

    public void reset() {
        state = State.IDLE;
        start = end = 0;
        ticks = 0;
    }

    /** Starts counting without a dungeon, for lag tracking in any world. */
    public void begin(long now) {
        state = State.RUNNING;
        start = now;
        ticks = 0;
    }

    public Event onMessage(String text, long now) {
        if (state != State.RUNNING && text.equals(START)) {
            begin(now);
            return Event.STARTED;
        }
        if (state == State.RUNNING && END.matcher(text).matches()) {
            state = State.DONE;
            end = now;
            return Event.ENDED;
        }
        return Event.NONE;
    }

    public void onServerTick() {
        if (state == State.RUNNING) ticks++;
    }

    public State state() { return state; }
    public int ticks() { return ticks; }

    public long realNanos(long now) {
        return switch (state) {
            case IDLE -> 0;
            case RUNNING -> now - start;
            case DONE -> end - start;
        };
    }

    /** Real time minus tick time. Never negative: ticks arriving in a burst can briefly run ahead. */
    public long lagNanos(long now) {
        return Math.max(0, realNanos(now) - ticks * TICK_NANOS);
    }
}
