package dev.hotdog;

import com.mojang.brigadier.Command;
import dev.hotdog.core.BloodRun;
import dev.hotdog.core.Format;
import dev.hotdog.core.RunClock;
import dev.hotdog.core.SecretTally;
import dev.hotdog.core.TabClass;
import dev.hotdog.ui.EditHudScreen;
import dev.hotdog.ui.FakeListScreen;
import dev.hotdog.ui.MenuScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class HotdogClient implements ClientModInitializer {
    public static final BloodRun RUN = new BloodRun();
    public static final RunClock CLOCK = new RunClock();
    public static final SecretTally SECRETS = new SecretTally();
    public static Config config = new Config();
    public static String playerClass;
    /** True between Mort starting a run and leaving that world. */
    static boolean inDungeon;

    private static final Pattern TEAM_SECRETS = Pattern.compile("^\\s*Secrets Found: (\\d+)$");
    private static final RunLog LOG = new RunLog();
    private static Supplier<Screen> screenToOpen;
    private static float lastBar = -1;
    private static boolean alertLogged;
    private static final long PROMPT_NANOS = 45_000_000_000L;
    private static long promptStarted;
    private static boolean prompting;
    private static int clientTicks;
    private static long lastServerTick;
    private static int teamSecrets = -1;
    private static final List<String> endOfRun = new ArrayList<>();
    private static int endDelay;

    @Override
    public void onInitializeClient() {
        config = Config.load();

        HudElementRegistry.attachElementBefore(VanillaHudElements.SLEEP,
            Identifier.fromNamespaceAndPath("hotdogclient", "hud"),
            (graphics, delta) -> Hud.render(graphics));

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> leaveWorld());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(HotdogClient::leaveWorld));
        ClientEntityEvents.ENTITY_UNLOAD.register((entity, level) -> SecretWatch.onItem(entity));
        ClientTickEvents.END_CLIENT_TICK.register(HotdogClient::onClientTick);

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> {
            // Short answers to the skip question. They only record while it is open.
            dispatcher.register(ClientCommands.literal("bty").executes(c -> answer("GOT the skip")));
            dispatcher.register(ClientCommands.literal("btn").executes(c -> answer("did NOT get the skip")));
            // /bloodtimer still works, so old habits don't break.
            for (String name : List.of("hotdog", "hd", "bloodtimer")) {
                dispatcher.register(ClientCommands.literal(name)
                    .executes(c -> open(MenuScreen::new))
                    .then(ClientCommands.literal("edit").executes(c -> open(EditHudScreen::new)))
                    .then(ClientCommands.literal("cheats").executes(c -> open(FakeListScreen::new)))
                    .then(ClientCommands.literal("toggle").executes(c -> {
                        config.modEnabled = !config.modEnabled;
                        config.save();
                        say("Mod " + (config.modEnabled ? "§bON" : "§cOFF"));
                        return Command.SINGLE_SUCCESS;
                    }))
                    .then(ClientCommands.literal("mark")
                        .then(ClientCommands.literal("skip").executes(c -> mark("GOT the skip")))
                        .then(ClientCommands.literal("noskip").executes(c -> mark("did NOT get the skip")))));
            }
        });
    }

    private static void onClientTick(Minecraft client) {
        if (client.player != null) {
            if (clientTicks++ % 10 == 0) readTabList(client);
            if (BloodRun.outsideMap(client.player.getX(), client.player.getZ()) && RUN.enterBoss()) {
                bossEntered("position " + Math.round(client.player.getX()) + ", " + Math.round(client.player.getZ()));
            }
            if (config.lagEverywhere && !inDungeon && CLOCK.state() == RunClock.State.IDLE && lastServerTick != 0) {
                CLOCK.begin(System.nanoTime());
            }
        }
        // Held back a second so it lands under Hypixel's own summary.
        if (!endOfRun.isEmpty() && --endDelay <= 0) {
            endOfRun.forEach(HotdogClient::say);
            endOfRun.clear();
        }
        // Screens open on the next tick, otherwise closing chat would close them again.
        if (screenToOpen == null) return;
        Screen screen = screenToOpen.get();
        screenToOpen = null;
        client.gui.setScreen(screen);
    }

    /** Drops a lag count that was running outside a dungeon. */
    public static void stopFreeLag() {
        if (!inDungeon) CLOCK.reset();
    }

    /** How long the server has been silent, or 0 when there is nothing to warn about. */
    static long spikeNanos(long now) {
        if (lastServerTick == 0 || Minecraft.getInstance().player == null) return 0;
        if (!config.lagSpikeEverywhere && !(inDungeon && CLOCK.state() == RunClock.State.RUNNING)) return 0;
        long gap = now - lastServerTick;
        // Past 30s it isn't a spike: this server has stopped sending ticks.
        return gap >= config.lagSpikeMs * 1_000_000L && gap < 30_000_000_000L ? gap : 0;
    }

    private static int answer(String verdict) {
        if (!prompting || System.nanoTime() - promptStarted > PROMPT_NANOS) {
            say("No skip question is open right now.");
            return Command.SINGLE_SUCCESS;
        }
        prompting = false;
        return mark(verdict);
    }

    private static void askAboutSkip() {
        prompting = true;
        promptStarted = System.nanoTime();
        chat(prefix()
            .append(Component.literal("§fDid you get the skip? "))
            .append(button("§b§l[YES]", "/bty"))
            .append(Component.literal("  "))
            .append(button("§c§l[NO]", "/btn"))
            .append(Component.literal(" §7(or type /bty or /btn, 45s)")));
    }

    private static Component button(String label, String command) {
        return Component.literal(label).withStyle(style -> style
            .withClickEvent(new ClickEvent.RunCommand(command))
            .withHoverEvent(new HoverEvent.ShowText(Component.literal("Run " + command))));
    }

    private static void readTabList(Minecraft client) {
        String name = client.getUser().getName();
        for (PlayerInfo info : client.player.connection.getOnlinePlayers()) {
            Component shown = info.getTabListDisplayName();
            if (shown == null) continue;
            String line = shown.getString().replaceAll("§.", "");
            String found = TabClass.of(line.trim(), name);
            if (found != null) playerClass = found;
            Matcher team = TEAM_SECRETS.matcher(line);
            if (team.matches()) teamSecrets = Integer.parseInt(team.group(1));
        }
    }

    private static void bossEntered(String how) {
        log("Boss detected by " + how);
        LOG.stop();
    }

    private static int open(Supplier<Screen> screen) {
        screenToOpen = screen;
        return Command.SINGLE_SUCCESS;
    }

    private static int mark(String verdict) {
        say(LOG.mark(verdict) ? "Saved to the latest logged run: " + verdict : "No logged run yet.");
        return Command.SINGLE_SUCCESS;
    }

    private static net.minecraft.network.chat.MutableComponent prefix() {
        return Component.literal("§9[§bHotdog§9] ");
    }

    private static void chat(Component message) {
        Minecraft.getInstance().gui.hud.getChat().addClientSystemMessage(message);
    }

    /** Only you see this; nothing is sent to the server. */
    private static void say(String message) {
        chat(prefix().append(Component.literal("§f" + message)));
    }

    private static void leaveWorld() {
        if (RUN.state() == BloodRun.State.RUNNING) log("Left before blood finished");
        LOG.stop();
        RUN.reset();
        CLOCK.reset();
        SECRETS.reset();
        inDungeon = false;
        lastServerTick = 0;
        teamSecrets = -1;
        lastBar = -1;
        alertLogged = false;
        playerClass = null;
    }

    private static void log(String what) {
        if (config.modEnabled && config.runLog) LOG.add(RUN.ticks(), RUN.elapsedNanos(System.nanoTime()), what);
    }

    public static void onServerTick() {
        lastServerTick = System.nanoTime();
        RUN.onServerTick();
        CLOCK.onServerTick();
        if (!alertLogged && config.skipAlert && RUN.state() == BloodRun.State.RUNNING && RUN.ticks() >= config.killTick) {
            alertLogged = true;
            log("Kill alert shown");
        }
    }

    /** @param received System.nanoTime() when the packet arrived */
    public static void onChat(String text, long received) {
        onRunChat(text, received);
        onBloodChat(text, received);
    }

    private static void onRunChat(String text, long received) {
        if (text.equals("That chest is locked!")) SECRETS.chestWasLocked();
        // Mort also ends a free-running lag count from lagEverywhere.
        if (text.equals(RunClock.START) && !inDungeon) CLOCK.reset();
        RunClock.Event event = CLOCK.onMessage(text, received);
        if (event == RunClock.Event.STARTED) {
            inDungeon = true;
            SECRETS.reset();
            teamSecrets = -1;
        } else if (event == RunClock.Event.ENDED && inDungeon && config.modEnabled) {
            endOfRun.clear();
            if (config.lagMessage) {
                String times = "Run §b" + Format.nanos(CLOCK.realNanos(received));
                times += CLOCK.ticks() == 0 ? " §8| §7no server ticks seen, so no lag figure"
                    : " §8| §7ticks §f" + Format.ticks(CLOCK.ticks()) + " §8| §7lag §c" + Format.nanos(CLOCK.lagNanos(received));
                endOfRun.add(times);
            }
            if (config.secretMessage) {
                String line = "Secrets §b" + SECRETS.total();
                if (SECRETS.total() > 0) line += " §7(" + SECRETS.breakdown() + ")";
                if (config.secretTeamTotal && teamSecrets >= 0) line += " §8| §7team §f" + teamSecrets;
                endOfRun.add(line);
            }
            endDelay = 20;
        }
    }

    private static void onBloodChat(String text, long received) {
        BloodRun.Event event = RUN.onMessage(text, received);
        if (event == BloodRun.Event.NONE) return;
        if (event == BloodRun.Event.BOSS_ENTERED) {
            bossEntered("boss chat");
            return;
        }

        if (event == BloodRun.Event.STARTED) {
            prompting = false;
            if (config.modEnabled && config.runLog) {
                LOG.start();
                log("Your class: " + (playerClass == null ? "not found" : playerClass));
            }
        }
        log(text.substring("[BOSS] ".length()));

        if (event == BloodRun.Event.FINISHED) {
            if (config.modEnabled && config.endMessage) sayResult();
            if (config.modEnabled && config.runLog && config.askSkip) askAboutSkip();
        }
    }

    public static void onWatcherBar(float percent) {
        if (RUN.state() != BloodRun.State.RUNNING || Math.abs(percent - lastBar) < 0.001f) return;
        lastBar = percent;
        log("Watcher bar at " + Math.round(percent * 100) + "%");
    }

    private static void sayResult() {
        String message = "Blood finished in §b" + describe(RUN.elapsedNanos(0), RUN.ticks());
        if (config.spawnTime && RUN.hasSpawnTime()) {
            message += " §8| §7spawns done at " + describe(RUN.spawnNanos(), RUN.spawnTicks());
        }
        say(message);
    }

    private static String describe(long nanos, int ticks) {
        return switch (config.timeMode) {
            case REAL -> Format.nanos(nanos);
            case TICK -> Format.ticks(ticks) + " §7(tick time)";
            case BOTH -> Format.nanos(nanos) + " §7(ticks: " + Format.ticks(ticks) + ")";
        };
    }
}
