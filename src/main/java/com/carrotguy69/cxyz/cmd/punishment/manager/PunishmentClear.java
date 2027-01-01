package com.carrotguy69.cxyz.cmd.punishment.manager;

import com.carrotguy69.cxyz.http.Request;
import com.carrotguy69.cxyz.messages.MessageKey;
import com.carrotguy69.cxyz.messages.MessageUtils;
import com.carrotguy69.cxyz.messages.utils.MapFormatters;
import com.carrotguy69.cxyz.models.db.NetworkPlayer;
import com.carrotguy69.cxyz.models.db.Punishment;
import com.carrotguy69.cxyz.models.config.CommandRestriction;
import com.carrotguy69.cxyz.utils.CommandUtils;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static com.carrotguy69.cxyz.CXYZ.*;

public class PunishmentClear implements CommandExecutor {
    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        args = CommandUtils.handleSilent(args);

        /*
        SYNTAX:
            /punishment clear <player>
            /punishment clear Alex
        */

        String node = "punishment.clear";
        if (!sender.hasPermission("cxyz." + node)) {
            MessageUtils.sendParsedMessage(sender, MessageKey.COMMAND_NO_ACCESS, Map.of("permission", node));
            return true;
        }

        if (CommandRestriction.handleRestricted(node, sender))
            return true;

        if (args.length == 0 && !(sender instanceof Player)) {
            MessageUtils.sendParsedMessage(sender, MessageKey.MISSING_GENERAL, Map.of("missing-args", "player"));
            return true;
        }

        String username = sender.getName();

        if (args.length >= 1) {
            username = args[0];
        }

        NetworkPlayer target = NetworkPlayer.getPlayerByUsername(username);

        if (target == null) {
            MessageUtils.sendParsedMessage(sender, MessageKey.PLAYER_NOT_FOUND, Map.of("username", username));
            return true;
        }

        List<Integer> toRemove = new ArrayList<>();

        for (Map.Entry<Integer, Punishment> entry : punishmentIDMap.entrySet()) {
            if (Objects.equals(entry.getValue().getTargetUUID(), target.getUUID().toString())) {
                toRemove.add(entry.getKey());
            }
        }

        for (int i : toRemove) {
            punishmentIDMap.remove(i);
        }

        Map<String, Object> commonMap = MapFormatters.playerFormatter(target);

        MessageUtils.sendParsedMessage(sender, MessageKey.PUNISHMENT_CLEAR, commonMap);

        Request.postRequest(apiBase + "/punishment/clear", gson.toJson(Map.of("uuid", target.getUUID().toString())));

        return true;
    }
}
