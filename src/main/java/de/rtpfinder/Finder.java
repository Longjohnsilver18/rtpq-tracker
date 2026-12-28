package de.rtpfinder;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

public final class Finder {
    private enum State { OFF, SEND_QUEUE, WAIT_MATCH, WAIT_PLAYER, WAIT_INVENTORY }

    private static State state = State.OFF;
    private static int ticks;
    private static String target;
    private static Vec3 lastPos;
    private static Object lastLevel;
    private static Pattern pattern;
    private static AbstractContainerMenu seen;
    private static int openTicks;

    public static boolean running() {
        return state != State.OFF;
    }

    public static void start() {
        pattern = null;
        if (!Config.nameRegex.isBlank()) {
            try {
                pattern = Pattern.compile(Config.nameRegex);
            } catch (PatternSyntaxException e) {
                say("Regex ist ungültig.");
                return;
            }
        }
        if (wanted().isEmpty()) {
            say("Kein Item eingetragen.");
            return;
        }
        say("Gestartet.");
        set(State.SEND_QUEUE);
    }

    public static void stop(String reason) {
        state = State.OFF;
        say(reason);
    }

    private static void set(State s) {
        state = s;
        ticks = 0;
    }

    public static void onChat(Component message) {
        if (state != State.WAIT_MATCH || pattern == null) return;
        Matcher m = pattern.matcher(message.getString());
        if (m.find() && m.groupCount() >= 1 && m.group(1) != null
                && m.group(1).matches("\\.?[A-Za-z0-9_]{3,16}")) {
            target = m.group(1);
            set(State.WAIT_PLAYER);
        }
    }

    public static void tick(Minecraft mc) {
        if (state == State.OFF) return;
        if (mc.player == null || mc.level == null || mc.getConnection() == null) {
            state = State.OFF;
            return;
        }
        if (!mc.player.isAlive()) {
            stop("Du bist gestorben, abgebrochen.");
            return;
        }
        ticks++;
        Vec3 pos = mc.player.position();
        boolean teleported = lastPos != null && (mc.level != lastLevel || pos.distanceTo(lastPos) > 50);
        lastPos = pos;
        lastLevel = mc.level;

        switch (state) {
            case SEND_QUEUE -> {
                // 3 Sekunden Pause, damit der Server nicht zugespammt wird
                if (ticks < 60) return;
                target = null;
                mc.getConnection().sendCommand("rtpqueue");
                set(State.WAIT_MATCH);
            }
            case WAIT_MATCH -> {
                if (teleported) {
                    set(State.WAIT_PLAYER);
                } else if (ticks > timeoutTicks()) {
                    // Nicht erneut senden: ein zweites /rtpqueue könnte die Queue verlassen
                    stop("Kein Gegner gefunden (Timeout). Bitte Queue prüfen.");
                }
            }
            case WAIT_PLAYER -> {
                // kurz warten, bis Chunks und Spieler geladen sind
                if (ticks < 30) return;
                if (target == null) target = nearestPlayer(mc);
                if (target != null) {
                    seen = mc.player.containerMenu;
                    openTicks = 0;
                    mc.getConnection().sendCommand("invsee " + target);
                    set(State.WAIT_INVENTORY);
                } else if (ticks > 200) {
                    stop("Teleportiert, aber keinen Spieler gefunden.");
                }
            }
            case WAIT_INVENTORY -> {
                AbstractContainerMenu menu = mc.player.containerMenu;
                if (mc.screen instanceof AbstractContainerScreen<?> && menu != mc.player.inventoryMenu && menu != seen) {
                    // 1 Sekunde warten, bis alle Items angekommen sind
                    if (++openTicks >= 20) scan(mc, menu);
                } else if (ticks > 100) {
                    stop("/invsee hat kein Inventar geöffnet (keine Rechte?).");
                }
            }
            default -> { }
        }
    }

    private static void scan(Minecraft mc, AbstractContainerMenu menu) {
        List<String> wanted = wanted();
        for (Slot slot : menu.slots) {
            // eigenes Inventar unten im Fenster überspringen
            if (slot.container == mc.player.getInventory() || !slot.hasItem()) continue;
            String id = BuiltInRegistries.ITEM.getKey(slot.getItem().getItem()).toString();
            if (wanted.contains(id)) {
                mc.player.playSound(SoundEvents.PLAYER_LEVELUP, 1f, 1f);
                stop("TREFFER: " + target + " hat " + id);
                return;
            }
        }
        say(target + " hat nichts davon, weiter.");
        mc.player.closeContainer();
        set(State.SEND_QUEUE);
    }

    private static String nearestPlayer(Minecraft mc) {
        return mc.level.players().stream()
                .filter(p -> p != mc.player && mc.getConnection().getPlayerInfo(p.getUUID()) != null)
                .min(Comparator.comparingDouble((AbstractClientPlayer p) -> p.distanceToSqr(mc.player)))
                .map(p -> p.getGameProfile().name())
                .orElse(null);
    }

    private static int timeoutTicks() {
        try {
            return Math.max(10, Integer.parseInt(Config.timeout.trim())) * 20;
        } catch (NumberFormatException e) {
            return 1200;
        }
    }

    private static List<String> wanted() {
        List<String> list = new ArrayList<>();
        for (String s : Config.items.split(",")) {
            String id = s.trim().toLowerCase();
            if (id.isEmpty()) continue;
            list.add(id.contains(":") ? id : "minecraft:" + id);
        }
        return list;
    }

    private static void say(String text) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.displayClientMessage(Component.literal("[RTPFinder] " + text), false);
    }
}
