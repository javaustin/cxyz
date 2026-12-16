package com.carrotguy69.cxyz.cmd;

import com.carrotguy69.cxyz.events.custom.NicknameUpdateEvent;
import com.carrotguy69.cxyz.events.custom.service.EventService;
import com.destroystokyo.paper.profile.PlayerProfile;
import com.carrotguy69.cxyz.messages.MessageKey;
import com.carrotguy69.cxyz.messages.MessageUtils;
import com.carrotguy69.cxyz.messages.utils.MapFormatters;
import com.carrotguy69.cxyz.models.db.NetworkPlayer;
import com.carrotguy69.cxyz.models.config.CommandRestriction;
import com.carrotguy69.cxyz.utils.CommandUtils;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Map;


public class Nickname implements CommandExecutor {

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String s, @NotNull String[] args) {
        args = CommandUtils.handleSilent(args);

        /*
        SYNTAX:
            /nickname <name>
            /nickname Skeppy
        */

        String node = "nickname";
        if (!sender.hasPermission("cxyz." + node)) {
            MessageUtils.sendParsedMessage(sender, MessageKey.COMMAND_NO_ACCESS, Map.of("permission", node));
            return true;
        }

        if (CommandRestriction.handleRestricted(node, sender))
            return true;

        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                MessageUtils.sendParsedMessage(sender, MessageKey.COMMAND_PLAYER_ONLY, Map.of());
                return true;
            }

            NetworkPlayer np = NetworkPlayer.resolvePlayer(player.getUniqueId());

            MessageUtils.sendParsedMessage(player, MessageKey.NICKNAME_VIEW, MapFormatters.playerFormatter(np));
            return true;
        }


        if (!(sender instanceof Player player)) {
            MessageUtils.sendParsedMessage(sender, MessageKey.COMMAND_PLAYER_ONLY, Map.of());
            return true;
        }

        NetworkPlayer np = NetworkPlayer.resolvePlayer(player.getUniqueId());

        String nickname = args[0];
        String previous = np.getNickname();

        if (nickname.equalsIgnoreCase("reset")) {


            np.setNickname("");

            applyProfileName(player);
            np.updateDisplayNames();

            np.sync();

            EventService.dispatch(new NicknameUpdateEvent(np, previous));

            MessageUtils.sendParsedMessage(player, MessageKey.NICKNAME_RESET, MapFormatters.playerFormatter(np));

            return true;
        }

        if (nickname.length() < 3|| nickname.length() > 16) {
            MessageUtils.sendParsedMessage(player, MessageKey.INVALID_NICKNAME_LENGTH, Map.of("input", args[0]));
            return true;
        }

        if (!nickname.matches("^[A-Za-z0-9_]+$")) {
            MessageUtils.sendParsedMessage(player, MessageKey.INVALID_NICKNAME_CHARACTERS, Map.of("input", args[0]));
            return true;
        }

        NetworkPlayer possiblePlayer = NetworkPlayer.getPlayerByUsername(args[0]);

        if (possiblePlayer != null) {
            MessageUtils.sendParsedMessage(player, MessageKey.INVALID_NICKNAME_TAKEN, Map.of("input", args[0]));
            return true;
        }


        np.setNickname(args[0]);

        applyProfileName(player);
        np.updateDisplayNames();
        // comment in favor of updateDisplayNames()
//        np.getPlayer().setDisplayName(np.getTopRank().getColor() + args[0]);
//        np.getPlayer().setPlayerListName(np.getDisplayName());
        np.sync();

        EventService.dispatch(new NicknameUpdateEvent(np, previous));
        MessageUtils.sendParsedMessage(player, MessageKey.NICKNAME_SET, MapFormatters.playerFormatter(np));

        return true;
    }

    /**
     * Changes the profile name while retaining the player's real UUID and all
     * existing profile properties, such as the current skin.
     */
    public static void applyProfileName(Player player) {
        NetworkPlayer networkPlayer = NetworkPlayer.resolvePlayer(player.getUniqueId());
        String name = networkPlayer.getNickname() == null || networkPlayer.getNickname().isBlank()
                ? player.getName()
                : networkPlayer.getNickname();

        PlayerProfile profile = player.getPlayerProfile();
        profile.setName(name);
        Skin.applyProfile(player, profile);
    }
}
