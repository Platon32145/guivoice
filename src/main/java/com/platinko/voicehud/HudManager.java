package com.platinko.voicehud;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/**
 * Состояние индикатора.
 * recordPacket() вызывается из потока голосового чата и только обновляет поля говорящего.
 * Всё остальное (показ/скрытие boss bar) выполняется в tick() в основном потоке.
 */
final class HudManager {

    private static final long FORGET_AFTER_NANOS = 30_000_000_000L;

    private static final class Speaker {
        final UUID id;
        volatile long lastNanos;
        volatile long startNanos;
        volatile boolean ended = true;
        volatile boolean whisper;
        volatile UUID groupId;

        Speaker(UUID id) {
            this.id = id;
        }
    }

    private static final class Row {
        final BossBar bar;
        Component title;

        Row(BossBar bar, Component title) {
            this.bar = bar;
            this.title = title;
        }
    }

    private final ToggleStore toggles;
    private final NameResolver names;
    private volatile Settings settings;
    private volatile Function<UUID, UUID> groupLookup = id -> null;

    private final ConcurrentHashMap<UUID, Speaker> speakers = new ConcurrentHashMap<>();
    /** viewer -> его единственный boss bar со строкой плашек. Только основной поток. */
    private final Map<UUID, Row> views = new HashMap<>();

    HudManager(Settings settings, ToggleStore toggles, NameResolver names) {
        this.settings = settings;
        this.toggles = toggles;
        this.names = names;
    }

    void setGroupLookup(Function<UUID, UUID> lookup) {
        this.groupLookup = lookup;
    }

    void reload(Settings newSettings) {
        clearAll();
        this.settings = newSettings;
    }

    /** Поток голосового чата. Должен быть быстрым и без обращений к Bukkit. */
    void recordPacket(UUID id, boolean whisper, UUID groupId, boolean end) {
        long now = System.nanoTime();
        Speaker sp = speakers.computeIfAbsent(id, Speaker::new);
        if (end) {
            sp.ended = true;
            return;
        }
        long holdNanos = settings.holdMs() * 1_000_000L;
        if (sp.ended || now - sp.lastNanos > holdNanos) {
            sp.startNanos = now;
        }
        sp.whisper = whisper;
        sp.groupId = groupId;
        sp.lastNanos = now;
        sp.ended = false;
    }

    /** Основной поток, раз в update-ticks. */
    void tick() {
        Settings st = settings;
        long now = System.nanoTime();
        long holdNanos = st.holdMs() * 1_000_000L;

        List<Speaker> live = new ArrayList<>();
        for (Iterator<Speaker> it = speakers.values().iterator(); it.hasNext(); ) {
            Speaker sp = it.next();
            boolean alive = !sp.ended && now - sp.lastNanos <= holdNanos;
            if (alive) {
                live.add(sp);
            } else if (now - sp.lastNanos > FORGET_AFTER_NANOS) {
                it.remove();
            }
        }
        if (live.isEmpty() && views.isEmpty()) {
            return;
        }
        live.sort(Comparator.comparingLong(x -> x.startNanos));

        Map<UUID, Segment> segments = new HashMap<>();
        for (Speaker sp : live) {
            segments.put(sp.id, buildSegment(st, sp.id));
        }

        Set<UUID> onlineIds = new HashSet<>();
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            onlineIds.add(viewer.getUniqueId());
            syncViewer(st, viewer, live, segments);
        }
        views.keySet().removeIf(id -> !onlineIds.contains(id));
    }

    private static final int PAD_L = 3;
    private static final int PAD_R = 3;
    private static final int MIC_GAP = 1;

    private record Segment(Component component, int width) {}

    private String displayName(Settings st, UUID id) {
        if ("character".equalsIgnoreCase(st.nameSource())) {
            return names.resolve(id, st.fallbackName());
        }
        Player p = Bukkit.getPlayer(id);
        return p != null ? p.getName() : st.fallbackName();
    }

    /**
     * Одна плашка: [серая плашка][назад на её ширину][отступ][микрофон][зазор][ник][добор до ширины плашки].
     * Ширина плашки считается по таблице ширин символов, поэтому подстраивается под длину ника.
     */
    private Segment buildSegment(Settings st, UUID speakerId) {
        String name = displayName(st, speakerId);
        int content = UiFont.MIC_ADVANCE + MIC_GAP + TextWidth.advance(name);
        int plate = PAD_L + (content - 1) + PAD_R;
        int trail = plate - PAD_L - content;

        TextComponent.Builder b = Component.text();
        b.append(Component.text(UiFont.plate(plate) + UiFont.shift(-plate) + UiFont.shift(PAD_L)).font(UiFont.FONT));
        b.append(Component.text(String.valueOf(UiFont.MIC), st.micColor()).font(UiFont.FONT));
        b.append(Component.text(UiFont.shift(MIC_GAP)).font(UiFont.FONT));
        b.append(Component.text(name, st.nameColor()));
        b.append(Component.text(UiFont.shift(trail)).font(UiFont.FONT));
        return new Segment(b.build(), plate);
    }

    /** Все говорящие в одной строке, по центру экрана: boss bar сам центрирует свой заголовок. */
    private void syncViewer(Settings st, Player viewer, List<Speaker> live, Map<UUID, Segment> segments) {
        UUID vid = viewer.getUniqueId();
        List<Speaker> want = new ArrayList<>();

        if (!live.isEmpty() && toggles.isEnabled(vid) && !viewer.hasPermission("voicehud.hide")) {
            UUID viewerGroup = null;
            boolean groupLoaded = false;
            int total = 0;
            for (Speaker sp : live) {
                if (want.size() >= st.maxSpeakers()) {
                    break;
                }
                if (sp.id.equals(vid)) {
                    continue; // себя не показываем
                }
                Player speaker = Bukkit.getPlayer(sp.id);
                if (speaker == null || !speaker.isOnline()) {
                    continue;
                }
                if (st.hideSpectators() && speaker.getGameMode() == GameMode.SPECTATOR) {
                    continue;
                }
                boolean show = false;
                if (st.showGroupMembers() && sp.groupId != null) {
                    if (!groupLoaded) {
                        viewerGroup = groupLookup.apply(vid);
                        groupLoaded = true;
                    }
                    show = sp.groupId.equals(viewerGroup);
                }
                if (!show) {
                    show = inRange(st, viewer, speaker, sp.whisper);
                }
                if (!show) {
                    continue;
                }
                int w = segments.get(sp.id).width() + (want.isEmpty() ? 0 : st.gap());
                if (!want.isEmpty() && total + w > st.maxWidth()) {
                    break; // не помещается в строку
                }
                total += w;
                want.add(sp);
            }
        }

        Row row = views.get(vid);
        if (want.isEmpty()) {
            if (row != null) {
                viewer.hideBossBar(row.bar);
                views.remove(vid);
            }
            return;
        }

        TextComponent.Builder line = Component.text();
        Component gap = Component.text(UiFont.shift(st.gap())).font(UiFont.FONT);
        boolean first = true;
        for (Speaker sp : want) {
            if (!first) {
                line.append(gap);
            }
            line.append(segments.get(sp.id).component());
            first = false;
        }
        Component title = line.build();

        if (row == null) {
            BossBar bar = BossBar.bossBar(title, 1.0f, BossBar.Color.WHITE, BossBar.Overlay.PROGRESS);
            viewer.showBossBar(bar);
            views.put(vid, new Row(bar, title));
        } else if (!row.title.equals(title)) {
            row.bar.name(title);
            row.title = title;
        }
    }

    private static boolean inRange(Settings st, Player viewer, Player speaker, boolean whisper) {
        Location a = viewer.getLocation();
        Location b = speaker.getLocation();
        if (a.getWorld() == null || !a.getWorld().equals(b.getWorld())) {
            return false;
        }
        double r = whisper ? st.whisperDistance() : st.hearDistance();
        return a.distanceSquared(b) <= r * r;
    }

    void onQuit(UUID id) {
        speakers.remove(id);
        views.remove(id);
    }

    void clearAll() {
        for (Map.Entry<UUID, Row> e : views.entrySet()) {
            Player p = Bukkit.getPlayer(e.getKey());
            if (p != null) {
                p.hideBossBar(e.getValue().bar);
            }
        }
        views.clear();
        speakers.clear();
    }
}
