package dev.hotdog.core;

import java.util.List;

/** Ready-made text for the fake cheat list. It is only text: none of these do anything. */
public final class Presets {
    public record Pack(String name, String heading, List<String> lines) {}

    public static final List<Pack> PACKS = List.of(
        new Pack("Classic", "Hotdog Client", List.of(
            "KillAura [Switch]", "Velocity 0% 0%", "Scaffold", "AutoClicker", "Reach [6.0]", "Sprint",
            "NoFall", "Fly [Hypixel]", "ESP", "Speed", "AntiBot", "Timer")),
        new Pack("SkyBlock", "Hotdog Client", List.of(
            "Secret Aura [Trust Me]", "Auto Blood Skip", "Diana Drop Hack [100%]", "RNG Meter Booster",
            "Jerry ESP", "Terminal Solver [Guess]", "Auto Fish [AFK IRL]", "Coin Dupe [Real]",
            "Necron Handle Magnet", "Party Finder Aimbot", "Bazaar Flipper [Broke]", "Mimic Detector")),
        new Pack("Hotdog", "Hotdog Client", List.of(
            "Ketchup Aura", "Mustard ESP", "Auto Relish", "Bun Velocity 0%", "Sausage Reach [6 inch]",
            "Onion Scaffold", "Glizzy Gladiator", "Grill [Timer 1.2x]", "AntiVegan", "NoBun",
            "Condiment Nuker", "Frankfurter Fly")),
        new Pack("Silly", "Totally Legit", List.of(
            "Skill Issue Fixer", "Auto Blame Teammate", "Lag Excuse Generator", "Touch Grass [OFF]",
            "Aim Assist [Grandma]", "Mom Says Dinner", "Anti Homework", "Cope [Max]", "W Key",
            "Breathing [Manual]", "Ping 999", "Definitely Not Cheating")));

    private Presets() {}
}
