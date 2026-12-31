package dev.hotdog.core;

import java.util.Locale;

public final class Format {
    private Format() {}

    public static String seconds(double s) {
        long cs = Math.round(s * 100);
        if (cs < 6000) return String.format(Locale.ROOT, "%d.%02ds", cs / 100, cs % 100);
        return String.format(Locale.ROOT, "%d:%02d.%02d", cs / 6000, cs / 100 % 60, cs % 100);
    }

    public static String nanos(long n) { return seconds(n / 1e9); }

    public static String ticks(int t) { return seconds(t / 20.0); }

    /** Countdown text for the kill alert, or null when nothing should show. */
    public static String alert(int ticks, int killTick) {
        int left = killTick - ticks;
        if (left > 60 || left <= -30) return null;
        return left > 0 ? Integer.toString((left + 19) / 20) : "Kill Mobs!";
    }
}
