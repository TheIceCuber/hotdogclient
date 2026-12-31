package dev.hotdog.core;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads a dungeon class from a tab list line such as "[250] Name (Mage L)". */
public final class TabClass {
    private static final Pattern LINE = Pattern.compile(
        "^\\[\\d+] (?:\\[[^]]+] )*([A-Za-z0-9_]{1,16}) .*\\((\\w+)(?: \\w+)?\\)$");

    private TabClass() {}

    /** @return the class on this line if it is this player's and they are alive, otherwise null */
    public static String of(String line, String player) {
        Matcher match = LINE.matcher(line);
        if (!match.matches() || !match.group(1).equals(player)) return null;
        return switch (match.group(2)) {
            case "Mage", "Archer", "Berserk", "Healer", "Tank" -> match.group(2);
            default -> null;
        };
    }
}
