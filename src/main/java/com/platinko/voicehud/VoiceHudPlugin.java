package com.platinko.voicehud;

import de.maxhenkel.voicechat.api.BukkitVoicechatService;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

public final class VoiceHudPlugin extends JavaPlugin implements Listener, TabExecutor {
    private HudManager hud;
    private ToggleStore toggles;
    private BukkitTask task;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        Settings settings = Settings.load(getConfig());
        toggles = new ToggleStore(this);
        hud = new HudManager(settings, toggles, new NameResolver(this));

        BukkitVoicechatService service = getServer().getServicesManager().load(BukkitVoicechatService.class);
        if (service == null) {
            getLogger().warning("Simple Voice Chat не найден: индикатор работать не будет.");
        } else {
            VoiceHudVoicechat voice = new VoiceHudVoicechat(this, hud);
            hud.setGroupLookup(voice::groupOf);
            service.registerPlugin(voice);
            getLogger().info("Подключено к Simple Voice Chat.");
        }

        getServer().getPluginManager().registerEvents(this, this);
        if (getCommand("voicehud") != null) {
            getCommand("voicehud").setExecutor(this);
            getCommand("voicehud").setTabCompleter(this);
        }
        startTask(settings);
    }

    @Override
    public void onDisable() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        if (hud != null) {
            hud.clearAll();
        }
    }

    private void startTask(Settings settings) {
        if (task != null) {
            task.cancel();
        }
        task = getServer().getScheduler().runTaskTimer(this, hud::tick, 20L, settings.updateTicks());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        hud.onQuit(event.getPlayer().getUniqueId());
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String sub = args.length > 0 ? args[0].toLowerCase() : "";
        switch (sub) {
            case "reload" -> {
                if (!sender.hasPermission("voicehud.admin")) {
                    sender.sendMessage(Component.text("Недостаточно прав.", NamedTextColor.RED));
                    return true;
                }
                reloadConfig();
                Settings settings = Settings.load(getConfig());
                hud.reload(settings);
                startTask(settings);
                sender.sendMessage(Component.text("VoiceHud: конфиг перечитан.", NamedTextColor.GREEN));
            }
            case "toggle" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(Component.text("Только для игроков.", NamedTextColor.RED));
                    return true;
                }
                boolean enabled = toggles.toggle(player.getUniqueId());
                player.sendMessage(Component.text(
                        enabled ? "Индикатор говорящих включён." : "Индикатор говорящих выключен.",
                        enabled ? NamedTextColor.GREEN : NamedTextColor.YELLOW));
            }
            default -> sender.sendMessage(Component.text("Использование: /voicehud <toggle|reload>", NamedTextColor.GRAY));
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return sender.hasPermission("voicehud.admin") ? List.of("toggle", "reload") : List.of("toggle");
        }
        return List.of();
    }
}
