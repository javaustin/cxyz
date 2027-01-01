package com.carrotguy69.cxyz.cmd;

import com.carrotguy69.cxyz.events.custom.NicknameUpdateEvent;
import com.carrotguy69.cxyz.events.custom.service.EventService;
import com.carrotguy69.cxyz.messages.MessageKey;
import com.carrotguy69.cxyz.messages.MessageUtils;
import com.carrotguy69.cxyz.messages.utils.MapFormatters;
import com.carrotguy69.cxyz.models.db.NetworkPlayer;
import com.destroystokyo.paper.profile.PlayerProfile;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Map;

public class Nickname extends _DisguiseCommand {
    public Nickname() {
        super("nickname");
    }

    @Override
    void onMissingInput(CommandSender sender, NetworkPlayer target) {
        MessageUtils.sendParsedMessage(sender, MessageKey.NICKNAME_VIEW, MapFormatters.playerFormatter(target));
    }

    @Override
    void reset(CommandSender sender, NetworkPlayer target) {
        update(sender, target, "", MessageKey.NICKNAME_RESET);
    }

    @Override
    void set(CommandSender sender, NetworkPlayer target, String input) {
        if (input.length() < 3 || input.length() > 16) {
            MessageUtils.sendParsedMessage(sender, MessageKey.INVALID_NICKNAME_LENGTH, Map.of("input", input));
        }
        else if (!input.matches("[A-Za-z0-9_]+")) {
            MessageUtils.sendParsedMessage(sender, MessageKey.INVALID_NICKNAME_CHARACTERS, Map.of("input", input));
        }
        else if (NetworkPlayer.getPlayerByUsername(input) != null) {
            MessageUtils.sendParsedMessage(sender, MessageKey.INVALID_NICKNAME_TAKEN, Map.of("input", input));
        }
        else {
            update(sender, target, input, MessageKey.NICKNAME_SET);
        }
    }

    private static void update(CommandSender sender, NetworkPlayer target, String nickname, MessageKey message) {
        String previous = target.getNickname();
        target.setNickname(nickname);
        applyProfileName(target.getPlayer());
        target.sync();
        EventService.dispatch(new NicknameUpdateEvent(target, previous));
        MessageUtils.sendParsedMessage(sender, message, MapFormatters.playerFormatter(target));
    }

    public static void applyProfileName(Player player) {
        NetworkPlayer target = NetworkPlayer.resolvePlayer(player.getUniqueId());
        String name = target.getDisplayName();
        PlayerProfile profile = player.getPlayerProfile();
        if (!name.equals(profile.getName())) {
            profile.setName(name);
            applyProfile(player, profile);
        }
        player.setDisplayName(target.getTopRank().getColor() + name);
        player.setPlayerListName(name);
        target.updateDisplayNames();
    }
}
