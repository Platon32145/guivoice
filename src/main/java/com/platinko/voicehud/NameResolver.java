package com.platinko.voicehud;

import java.lang.reflect.Method;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

/**
 * Имя активного персонажа из CharacterSwitcher. Через reflection, чтобы не зависеть от плагина
 * при компиляции и не падать, если его нет. Ник игрока не возвращается никогда.
 */
final class NameResolver {
    private final VoiceHudPlugin plugin;
    private Method getCharacterManager;
    private Method getActiveCharacter;
    private Method getName;
    private boolean warned;

    NameResolver(VoiceHudPlugin plugin) {
        this.plugin = plugin;
    }

    String resolve(UUID id, String fallback) {
        Plugin cs = Bukkit.getPluginManager().getPlugin("CharacterSwitcher");
        if (cs == null || !cs.isEnabled()) {
            return fallback;
        }
        try {
            if (getCharacterManager == null) {
                getCharacterManager = cs.getClass().getMethod("getCharacterManager");
            }
            Object manager = getCharacterManager.invoke(cs);
            if (manager == null) {
                return fallback;
            }
            if (getActiveCharacter == null) {
                getActiveCharacter = manager.getClass().getMethod("getActiveCharacter", UUID.class);
            }
            Object character = getActiveCharacter.invoke(manager, id);
            if (character == null) {
                return fallback;
            }
            if (getName == null) {
                getName = character.getClass().getMethod("getName");
            }
            Object name = getName.invoke(character);
            if (name instanceof String s && !s.isBlank()) {
                return s;
            }
        } catch (Throwable t) {
            if (!warned) {
                warned = true;
                plugin.getLogger().warning("Не удалось получить имя персонажа из CharacterSwitcher: " + t);
            }
        }
        return fallback;
    }
}
