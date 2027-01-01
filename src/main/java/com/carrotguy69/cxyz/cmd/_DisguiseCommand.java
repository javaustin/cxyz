package com.carrotguy69.cxyz.cmd;

import com.carrotguy69.cxyz.CXYZ;
import com.carrotguy69.cxyz.messages.MessageKey;
import com.carrotguy69.cxyz.messages.MessageUtils;
import com.carrotguy69.cxyz.messages.utils.MapFormatters;
import com.carrotguy69.cxyz.models.config.CommandRestriction;
import com.carrotguy69.cxyz.models.db.NetworkPlayer;
import com.carrotguy69.cxyz.utils.CommandUtils;
import com.destroystokyo.paper.profile.PlayerProfile;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

abstract class _DisguiseCommand implements CommandExecutor {
    private final String node;

    _DisguiseCommand(String node) {
        this.node = node;
    }

    @Override
    public final boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                                   @NotNull String label, @NotNull String[] args) {
        args = CommandUtils.handleSilent(args);
        if (!sender.hasPermission("cxyz." + node)) {
            MessageUtils.sendParsedMessage(sender, MessageKey.COMMAND_NO_ACCESS, Map.of("permission", node));
            return true;
        }
        if (CommandRestriction.handleRestricted(node, sender)) return true;

        NetworkPlayer target;
        if (args.length > 1 && node.equals("skin") && sender.hasPermission("cxyz.skin.others")) {
            target = NetworkPlayer.getPlayerByUsername(args[1]);
            if (target == null) {
                MessageUtils.sendParsedMessage(sender, MessageKey.PLAYER_NOT_FOUND, Map.of("username", args[1]));
                return true;
            }
            if (target.getPlayer() == null) {
                MessageUtils.sendParsedMessage(sender, MessageKey.PLAYER_IS_OFFLINE, MapFormatters.playerFormatter(target));
                return true;
            }
        } else if (sender instanceof Player player) {
            target = NetworkPlayer.resolvePlayer(player.getUniqueId());
        } else {
            MessageUtils.sendParsedMessage(sender, MessageKey.COMMAND_PLAYER_ONLY, Map.of());
            return true;
        }

        if (args.length == 0) {
            onMissingInput(sender, target);
        } else if (isReset(target, args[0])) {
            reset(sender, target);
        } else {
            set(sender, target, args[0]);
        }
        return true;
    }

    abstract void onMissingInput(CommandSender sender, NetworkPlayer target);
    abstract void reset(CommandSender sender, NetworkPlayer target);
    abstract void set(CommandSender sender, NetworkPlayer target, String input);

    static boolean isReset(NetworkPlayer target, String input) {
        // Player.getName() can already be the disguise.
        return input.equalsIgnoreCase("reset") || input.equalsIgnoreCase(target.getUsername());
    }

    static void applyProfile(Player target, PlayerProfile profile) {
        target.setPlayerProfile(profile);
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (viewer.equals(target) || !viewer.canSee(target)) continue;
            viewer.hidePlayer(CXYZ.plugin, target);
            viewer.showPlayer(CXYZ.plugin, target);
        }
    }
}
