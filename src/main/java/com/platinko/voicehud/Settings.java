package com.platinko.voicehud;

import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.configuration.file.FileConfiguration;

/** Неизменяемый снимок настроек из config.yml. */
record Settings(
        long holdMs,
        int updateTicks,
        int maxSpeakers,
        int maxWidth,
        int gap,
        boolean showGroupMembers,
        boolean hideSpectators,
        double hearDistance,
        double whisperDistance,
        String nameSource,
        TextColor micColor,
        String fallbackName,
        TextColor nameColor,
        boolean debug) {

    static Settings load(FileConfiguration c) {
        TextColor color = TextColor.fromHexString(c.getString("name-color", "#ffffff"));
        if (color == null) {
            color = NamedTextColor.WHITE;
        }
        TextColor micColor = TextColor.fromHexString(c.getString("mic-color", "#55ff55"));
        if (micColor == null) {
            micColor = NamedTextColor.GREEN;
        }
        return new Settings(
                Math.max(100L, c.getLong("hold-ms", 400L)),
                Math.max(1, c.getInt("update-ticks", 2)),
                Math.max(1, c.getInt("max-speakers", 6)),
                Math.max(40, c.getInt("max-width", 380)),
                Math.max(0, c.getInt("gap", 4)),
                c.getBoolean("show-group-members", true),
                c.getBoolean("hide-spectators", true),
                Math.max(1.0, c.getDouble("hear-distance", 48.0)),
                Math.max(1.0, c.getDouble("whisper-distance", 24.0)),
                c.getString("name-source", "nick"),
                micColor,
                c.getString("fallback-name", "Неизвестный"),
                color,
                c.getBoolean("debug", false));
    }
}
