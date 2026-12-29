package com.carrotguy69.cxyz.cmd.punishment;

import com.carrotguy69.cxyz.CXYZ;
import com.carrotguy69.cxyz.cmd.Broadcast;
import com.carrotguy69.cxyz.messages.MessageKey;
import com.carrotguy69.cxyz.messages.MessageUtils;
import com.carrotguy69.cxyz.messages.utils.MapFormatters;
import com.carrotguy69.cxyz.messages.utils.MessageGrabber;
import com.carrotguy69.cxyz.models.db.NetworkPlayer;
import com.carrotguy69.cxyz.models.db.Punishment;
import com.carrotguy69.cxyz.other.Logger;
import com.carrotguy69.cxyz.models.config.CommandRestriction;
import com.carrotguy69.cxyz.utils.JsonConverters;
import com.carrotguy69.cxyz.utils.ObjectUtils;
import com.carrotguy69.cxyz.utils.TimeUtils;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.carrotguy69.cxyz.CXYZ.configYaml;
import static com.carrotguy69.cxyz.CXYZ.f;
import static com.carrotguy69.cxyz.CXYZ.punishmentIDMap;
import static com.carrotguy69.cxyz.messages.MessageParser.unescape;

public class Kick implements CommandExecutor {


    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String s, @NotNull String[] args) {

        /*
        SYNTAX:
            /kick <player> [reason] [-f | -s]
            /kick LoudSteve 24h too loud!
        */


        String node = "kick";
        if (!sender.hasPermission("cxyz." + node)) {
            MessageUtils.sendParsedMessage(sender, MessageKey.COMMAND_NO_ACCESS, Map.of("permission", node));
            return true;
        }

        if (CommandRestriction.handleRestricted(node, sender))
            return true;

        boolean silent = false;
        boolean force = false; // In the future we will use this to skip a GUI menu

        if (List.of(args).contains("-s")) {
            args = ObjectUtils.removeItem(args, "-s");
            silent = true;
        }

        if (List.of(args).contains("-f")) {
            args = ObjectUtils.removeItem(args, "-f");
            force = true;
        }

        if (args.length == 0) {
            MessageUtils.sendParsedMessage(sender, MessageKey.MISSING_GENERAL, Map.of("missing-args", "player, reason"));
            return true;
        }

        String defaultReason = configYaml.getString("punishments.defaults.reasons.ban");

        if (args.length == 1) {
            // Only the player was provided - we still can execute with this
            String targetPlayer = args[0];

            kick(sender, targetPlayer, defaultReason, silent, force);
            return true;
        }

        if (args.length >= 2) {
            // All necessary args are provided

            String targetPlayer = args[0];
            String reason = String.join(" ", ObjectUtils.slice(args, 1, args.length));

            kick(sender, targetPlayer, reason, silent, force);
        }

        return true;
    }

    private void kick(CommandSender sender, String targetPlayer, String reason, boolean silent, boolean force) {
        NetworkPlayer player = NetworkPlayer.getPlayerByUsername(targetPlayer);

        if (player == null) {
            MessageUtils.sendParsedMessage(sender, MessageKey.PLAYER_NOT_FOUND, Map.of("username", targetPlayer));
            return;
        }

        if (!player.isOnline() || player.getPlayer() == null) {
            MessageUtils.sendParsedMessage(sender, MessageKey.PLAYER_IS_OFFLINE, MapFormatters.playerFormatter(player));
            return;
        }

        String modUUID;
        String modUsername;

        if (!(sender instanceof Player)) {
            modUUID = "console";
            modUsername = "console";
        }
        else {
            Player modPlayer = (Player) sender;

            NetworkPlayer moderator = NetworkPlayer.resolvePlayer(modPlayer.getUniqueId());

            if (moderator.getTopRank().getHierarchy() <= player.getTopRank().getHierarchy()) {
                MessageUtils.sendParsedMessage(sender, MessageKey.PLAYER_OUTRANKS_SENDER, MapFormatters.playerSenderFormatter(player, moderator));
                return;
            }

            // This is just for logging purposes, when a player tries to talk or reconnect,
            // the server generates the message based off of the NetworkPlayer information it has right now.
            modUUID = moderator.getUUID().toString();
            modUsername = moderator.getUsername();
        }

        if (modUUID.equalsIgnoreCase(player.getUUID().toString())) {
            MessageUtils.sendParsedMessage(sender, MessageKey.PLAYER_IS_SELF, Map.of());
            return;
        }

        Punishment punishment = new Punishment();


        // We are 99% sure that our ID is correct. In the case that it isn't, it is corrected by the backend.
        // When a player joins again or a mod looks up the punishment after the original event, the message is generated with the updated value.
        long issuedTimestamp = TimeUtils.unixTimeNow();

        long duration = (configYaml.getLong("punishments.defaults.durations.effective-until.kick", -1));
        long expireDuration = (configYaml.getLong("punishments.defaults.durations.expire.kick", -1));

        punishment.setID(Punishment.guessNextID());

        punishment.setUUID(player.getUUID().toString());
        punishment.setTargetUsername(player.getUsername());
        punishment.setModUUID(modUUID);
        punishment.setModUsername(modUsername);
        punishment.setType(String.valueOf(Punishment.PunishmentType.KICK));
        punishment.setEffectiveUntilTimestamp(duration == -1 ? -1 : issuedTimestamp + duration);
        punishment.setExpireTimestamp(expireDuration == -1 ? -1 : issuedTimestamp + expireDuration);
        punishment.setIssuedTimestamp(issuedTimestamp);
        punishment.setReason(reason);
        punishment.setEnforced(true);
        punishment.setSilent(silent);

        punishment.set()
                .thenAccept(res -> {
                    Map<String, Object> responseJSON = JsonConverters.toMap(res.responseBody);

                    Object punishmentObject = responseJSON.get("punishment");

                    if (punishmentObject != null) {
                        Map<String, Object> punishmentJSON = (Map<String, Object>) punishmentObject;

                        int correctID = (int) punishmentJSON.get("id");

                        punishment.setID(correctID);
                    }
                })
                .whenComplete((_, error) -> {
                    // Runs regardless of error

                    if (error != null) {
                        Logger.severe("Punishment response failed! Applying locally");
                    }

                    punishmentIDMap.put(punishment.getID(), punishment);

                    Bukkit.getScheduler().runTask(CXYZ.plugin, _ ->
                            enforce(sender, punishment, true)
                    );
                });
    }

    public static void enforce(CommandSender sender, Punishment punishment, boolean forwardToOtherServers) {
        Player player = Bukkit.getPlayer(UUID.fromString(punishment.getTargetUUID()));

        Map<String, Object> commonMap = MapFormatters.punishmentFormatter(sender, punishment);

        String playerMessage = MessageGrabber.grab(MessageKey.PUNISHMENT_KICK_PLAYER_MESSAGE, commonMap);
        String modMessage = MessageGrabber.grab(MessageKey.PUNISHMENT_KICK_MOD_MESSAGE, commonMap);
        String logMessage = MessageGrabber.grab(MessageKey.PUNISHMENT_KICK_LOG_MESSAGE, commonMap);
        String announcement = MessageGrabber.grab(MessageKey.PUNISHMENT_KICK_ANNOUNCEMENT, commonMap);

        Logger.debugPunishment(playerMessage);
        Logger.debugPunishment(modMessage);
        Logger.debugPunishment(logMessage);
        Logger.debugPunishment(announcement);

        if (player != null) {
            player.kickPlayer(f(String.join("\n", unescape(playerMessage))));
        }

        if (!modMessage.isEmpty()) {
            MessageUtils.sendParsedMessage(sender, MessageKey.PUNISHMENT_KICK_MOD_MESSAGE, commonMap);
        }

        if (!logMessage.isEmpty()) {
            Logger.punishment(MessageGrabber.grab(MessageKey.PUNISHMENT_KICK_LOG_MESSAGE), commonMap);
        }

        if (!punishment.isSilent() && !announcement.isEmpty())
            Broadcast.broadcast(MessageGrabber.grab(MessageKey.PUNISHMENT_KICK_ANNOUNCEMENT), commonMap, forwardToOtherServers);
    }

}
