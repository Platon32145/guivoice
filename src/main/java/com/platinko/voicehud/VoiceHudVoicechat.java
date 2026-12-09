package com.platinko.voicehud;

import de.maxhenkel.voicechat.api.Group;
import de.maxhenkel.voicechat.api.VoicechatApi;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStartedEvent;
import de.maxhenkel.voicechat.api.packets.MicrophonePacket;
import java.util.UUID;
import org.bukkit.entity.Player;

/** Подключение к Simple Voice Chat: слушает серверное событие микрофона. */
final class VoiceHudVoicechat implements VoicechatPlugin {
    private final VoiceHudPlugin plugin;
    private final HudManager hud;
    private volatile VoicechatServerApi serverApi;

    VoiceHudVoicechat(VoiceHudPlugin plugin, HudManager hud) {
        this.plugin = plugin;
        this.hud = hud;
    }

    @Override
    public String getPluginId() {
        return "voicehud";
    }

    @Override
    public void initialize(VoicechatApi api) {
        if (api instanceof VoicechatServerApi s) {
            this.serverApi = s;
        }
    }

    @Override
    public void registerEvents(EventRegistration registration) {
        registration.registerEvent(VoicechatServerStartedEvent.class, e -> serverApi = e.getVoicechat());
        registration.registerEvent(MicrophonePacketEvent.class, this::onMicrophone);
    }

    /** Поток голосового чата, не основной. Только обновляем состояние. */
    private void onMicrophone(MicrophonePacketEvent event) {
        VoicechatConnection connection = event.getSenderConnection();
        if (connection == null || connection.isDisabled()) {
            return;
        }
        Object raw = connection.getPlayer().getPlayer();
        if (!(raw instanceof Player player)) {
            return;
        }
        MicrophonePacket packet = event.getPacket();
        byte[] data = packet.getOpusEncodedData();
        boolean end = data == null || data.length == 0; // пустой пакет = конец речи
        Group group = connection.getGroup();
        hud.recordPacket(player.getUniqueId(), packet.isWhispering(), group == null ? null : group.getId(), end);
    }

    /** Группа SVC игрока (для показа участников группы вне зоны слышимости). Основной поток. */
    UUID groupOf(UUID playerId) {
        VoicechatServerApi api = serverApi;
        if (api == null) {
            return null;
        }
        VoicechatConnection c = api.getConnectionOf(playerId);
        if (c == null) {
            return null;
        }
        Group g = c.getGroup();
        return g == null ? null : g.getId();
    }
}
