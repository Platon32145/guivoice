package com.platinko.voicehud;

import java.io.File;
import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.bukkit.configuration.file.YamlConfiguration;

/** Игроки, которые сами отключили индикатор (/voicehud toggle). Хранится в players.yml. */
final class ToggleStore {
    private final VoiceHudPlugin plugin;
    private final File file;
    private final Set<UUID> disabled = new HashSet<>();

    ToggleStore(VoiceHudPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "players.yml");
        load();
    }

    private void load() {
        disabled.clear();
        if (!file.exists()) {
            return;
        }
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        List<String> list = y.getStringList("disabled");
        for (String s : list) {
            try {
                disabled.add(UUID.fromString(s));
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    boolean isEnabled(UUID id) {
        return !disabled.contains(id);
    }

    /** @return новое состояние: true = индикатор включён. */
    boolean toggle(UUID id) {
        boolean nowEnabled;
        if (disabled.remove(id)) {
            nowEnabled = true;
        } else {
            disabled.add(id);
            nowEnabled = false;
        }
        save();
        return nowEnabled;
    }

    private void save() {
        YamlConfiguration y = new YamlConfiguration();
        y.set("disabled", disabled.stream().map(UUID::toString).toList());
        try {
            plugin.getDataFolder().mkdirs();
            y.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Не удалось сохранить players.yml: " + e.getMessage());
        }
    }
}
