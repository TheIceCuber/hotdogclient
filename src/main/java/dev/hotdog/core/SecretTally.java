package dev.hotdog.core;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Your own secrets this run. Each block, item or bat only counts once. */
public final class SecretTally {
    public enum Type {
        CHEST("chest"), ITEM("item"), BAT("bat"), ESSENCE("essence"), KEY("key");

        public final String word;

        Type(String word) { this.word = word; }
    }

    private final Map<Type, Integer> counts = new EnumMap<>(Type.class);
    private final Set<String> seen = new HashSet<>();
    private String lastChest;

    public void reset() {
        counts.clear();
        seen.clear();
        lastChest = null;
    }

    public boolean add(Type type, String id) {
        if (!seen.add(type + ":" + id)) return false;
        counts.merge(type, 1, Integer::sum);
        if (type == Type.CHEST) lastChest = id;
        return true;
    }

    /** "That chest is locked!" means the last chest click did not count. */
    public void chestWasLocked() {
        if (lastChest == null || !seen.remove(Type.CHEST + ":" + lastChest)) return;
        counts.merge(Type.CHEST, -1, Integer::sum);
        lastChest = null;
    }

    public int total() {
        int sum = 0;
        for (int n : counts.values()) sum += n;
        return sum;
    }

    /** Such as "5 chest, 3 item, 2 bat". Empty when nothing was found. */
    public String breakdown() {
        StringBuilder out = new StringBuilder();
        for (Type type : Type.values()) {
            int n = counts.getOrDefault(type, 0);
            if (n <= 0) continue;
            if (!out.isEmpty()) out.append(", ");
            out.append(n).append(' ').append(type.word);
        }
        return out.toString();
    }
}
