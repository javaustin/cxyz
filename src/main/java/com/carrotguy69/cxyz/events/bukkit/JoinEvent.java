package com.carrotguy69.cxyz.events.bukkit;

import com.carrotguy69.cxyz.CXYZ;
import com.carrotguy69.cxyz.cmd.Nickname;
import com.carrotguy69.cxyz.cmd.Skin;
import com.carrotguy69.cxyz.cmd.Vanish;
import com.carrotguy69.cxyz.events.custom.service.EventService;
import com.carrotguy69.cxyz.messages.MessageKey;
import com.carrotguy69.cxyz.messages.MessageUtils;
import com.carrotguy69.cxyz.messages.utils.MapFormatters;
import com.carrotguy69.cxyz.messages.utils.MessageGrabber;
import com.carrotguy69.cxyz.models.config.cosmetics.Cosmetic;
import com.carrotguy69.cxyz.models.db.NetworkPlayer;
import com.carrotguy69.cxyz.utils.JsonConverters;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerJoinEvent;

import java.util.Map;

import static com.carrotguy69.cxyz.CXYZ.enabledCosmeticTypes;
import static com.carrotguy69.cxyz.CXYZ.f;
import static com.carrotguy69.cxyz.messages.MessageUtils.formatPlaceholders;

public class JoinEvent {

    public static void onJoin(PlayerJoinEvent e) {

        Player p = e.getPlayer();

        boolean create = !NetworkPlayer.exists(p.getUniqueId());
        NetworkPlayer np = NetworkPlayer.resolvePlayer(p.getUniqueId());

        np.updateWithPlayer(p);

        if (create) {
            np.create()
                .thenAccept(res -> {
                    Map<String, Object> responseJSON = JsonConverters.toMap(res.responseBody);

                    Object userObject = responseJSON.get("user");

                    if (userObject != null) {
                        Map<String, Object> userJSON = (Map<String, Object>) userObject;

                        int correctJoinPos = (int) userJSON.get("join_position");

                        np.setJoinPosition(correctJoinPos);
                    }
                })
                .whenComplete((_, error) -> {
                    Bukkit.getScheduler().runTask(CXYZ.plugin, t -> {
                        com.carrotguy69.cxyz.events.custom.JoinEvent customJoinEvent = new com.carrotguy69.cxyz.events.custom.JoinEvent(np);
                        EventService.dispatch(customJoinEvent);
                    });
                });
        }

        else {
            np.sync();
        }

        // Keep the joined player in the local cache so heartbeat and quit handling
        // continue updating the same NetworkPlayer instance.
        CXYZ.users.put(np.getUUID(), np);

        String joinMessage = f(formatPlaceholders(CXYZ.playerJoinMessage, MapFormatters.playerFormatter(np)));

        e.setJoinMessage(joinMessage);

        // Hide any vanished player from this current player
        for (NetworkPlayer vanisher : CXYZ.users.values().stream().filter(NetworkPlayer::isVanished).toList()) {
            if (!np.isVisibleTo(vanisher) && np.getPlayer() != null && vanisher.getPlayer() != null && vanisher.getUUID() != np.getUUID()) {
                np.getPlayer().hidePlayer(CXYZ.plugin, vanisher.getPlayer());
            }
        }

        // Physically unequip all cosmetics, then re-equip the ones listed in equipped_cosmetics.
        np.unEquipAllCosmetics(false);

        // Since we did not update the state of `equipped_cosmetics` (by the false flag in the above line), the getEquippedCosmetics method still has the players' equipped cosmetic preferences
        for (Cosmetic cosmetic : np.getEquippedCosmetics()) {
            if (enabledCosmeticTypes.contains(cosmetic.getType())) {
                np.equipCosmetic(cosmetic);
            }
        }

        // If the current player is listed as vanished, vanish them!
        if (np.isVanished()) {
            Vanish.setVanish(np, true);
            np.getPlayer().setInvisible(true);
            e.setJoinMessage("");

            MessageUtils.sendActionBar(np.getPlayer(), formatPlaceholders(MessageGrabber.grab(MessageKey.VANISH_JOIN), MapFormatters.playerFormatter(np)));
        }
        else {
            np.getPlayer().setInvisible(false);
            Vanish.setVanish(np, false);
        }

        // in case there is a chat tag or rank thing
        np.updateDisplayNames();

        // Restore the actual profile name after reconnecting. The NetworkPlayer
        // username remains the real account identity used by network sync.
        Nickname.applyProfileName(p);

        Skin.equipSkin(null, p);


        if (!create) {
            // Creating a user requires an async database response, so it dispatches the event asynchronously.
            // This event should only dispatch after all the logic we need done is completely finished.
            // We cannot dispatch our own event with a half-baked user object.

            com.carrotguy69.cxyz.events.custom.JoinEvent customJoinEvent = new com.carrotguy69.cxyz.events.custom.JoinEvent(np);
            EventService.dispatch(customJoinEvent);
        }
    }

}
