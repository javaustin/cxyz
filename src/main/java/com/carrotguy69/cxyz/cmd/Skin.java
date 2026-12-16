package com.carrotguy69.cxyz.cmd;

import com.carrotguy69.cxyz.CXYZ;
import com.destroystokyo.paper.profile.PlayerProfile;
import com.carrotguy69.cxyz.messages.MessageKey;
import com.carrotguy69.cxyz.messages.MessageUtils;
import com.carrotguy69.cxyz.messages.utils.MapFormatters;
import com.carrotguy69.cxyz.models.config.CommandRestriction;
import com.carrotguy69.cxyz.models.db.NetworkPlayer;
import com.carrotguy69.cxyz.utils.CommandUtils;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class Skin implements CommandExecutor {

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        /*
        SYNTAX:
            /skin <skin-owner> [player]
            /skin reset [player]
            /skin Notch
        */
        args = CommandUtils.handleSilent(args);

        String node = "skin";
        if (!sender.hasPermission("cxyz." + node)) {
            MessageUtils.sendParsedMessage(sender, MessageKey.COMMAND_NO_ACCESS, Map.of("permission", node));
            return true;
        }

        if (CommandRestriction.handleRestricted(node, sender))
            return true;

        if (args.length == 0) {
            MessageUtils.sendParsedMessage(sender, MessageKey.MISSING_GENERAL, Map.of("missing-args", "skin-owner"));
            return true;
        }

        boolean reset = args[0].equalsIgnoreCase("reset");

        if (args.length == 1 || !sender.hasPermission("cxyz." + node + ".others")) {

            if (!(sender instanceof Player)) {
                MessageUtils.sendParsedMessage(sender, MessageKey.COMMAND_PLAYER_ONLY, Map.of());
                return true;
            }

            NetworkPlayer np = NetworkPlayer.resolvePlayer(((Player) sender).getUniqueId());

            np.setSkinName(reset ? null : args[0]);

            if (reset || args[0].equalsIgnoreCase(((Player) sender).getName()))
                resetSkin(sender, (Player) sender);
            else
                equipSkin(sender, (Player) sender);

            // Save the new skin_name set by the Skin functions
            np.sync();

            return true;
        }

        // This execution path is reserved for those with the "cxyz.skin.others" permission.

        NetworkPlayer targetNP = NetworkPlayer.getPlayerByUsername(args[1]);

        if (targetNP == null) {
            MessageUtils.sendParsedMessage(sender, MessageKey.PLAYER_NOT_FOUND, Map.of("username", args[1]));
            return true;
        }

        if (targetNP.getPlayer() == null) {
            MessageUtils.sendParsedMessage(sender, MessageKey.PLAYER_IS_OFFLINE, MapFormatters.playerFormatter(targetNP));
            return true;
        }

        targetNP.setSkinName(reset ? null : args[0]);

        if (reset || args[0].equalsIgnoreCase(targetNP.getPlayer().getName()))
            resetSkin(sender, targetNP.getPlayer());
        else
            equipSkin(sender, targetNP.getPlayer());

        // Save the new skin_name set by the Skin functions
        targetNP.sync();

        return true;
    }

    public static void equipSkin(@Nullable CommandSender sender, @NotNull Player target) throws IllegalArgumentException {

        NetworkPlayer np = NetworkPlayer.resolvePlayer(target.getUniqueId());
        String skinOwnerName = np.getSkinName();

        if (skinOwnerName == null || skinOwnerName.isBlank()) {
            resetSkin(sender, target);
            return;
        }

        CXYZ.originalPlayerProfiles.putIfAbsent(target.getUniqueId(), target.getPlayerProfile().clone());

        String cacheKey = skinOwnerName.toLowerCase(Locale.ROOT);
        if (CXYZ.cachedSkins.containsKey(cacheKey)) {
            CXYZ.CachedPlayerProfile cachedProfile = CXYZ.cachedSkins.get(cacheKey);

            PlayerProfile playerProfile = target.getPlayerProfile();
            playerProfile.setTextures(cachedProfile.textures());
            playerProfile.setProperties(cachedProfile.properties());
            applyProfile(target, playerProfile);

            Map<String, Object> commonMap = new HashMap<>(Map.of("skin-owner-name", cachedProfile.trueUsername()));
            commonMap.putAll(MapFormatters.playerFormatter(NetworkPlayer.resolvePlayer(target.getUniqueId())));

            if (sender == null)
                return;

            if (sender == target)
                MessageUtils.sendParsedMessage(sender, MessageKey.SKIN_APPLIED_SELF, commonMap);
            else
                MessageUtils.sendParsedMessage(sender, MessageKey.SKIN_APPLIED, commonMap);

            return;
        }

        PlayerProfile requestedProfile = Bukkit.createProfile(skinOwnerName);

        requestedProfile.update().thenAcceptAsync(resolvedProfile -> {
            if (resolvedProfile.getTextures().getSkin() == null) {
                MessageUtils.sendParsedMessage(sender, MessageKey.SKIN_NOT_FOUND, Map.of("skin-owner-name", skinOwnerName));
                return;
            }

            if (!target.isOnline()) {
                throw new RuntimeException("Player left before skin could be applied.");
            }

            PlayerProfile playerProfile = target.getPlayerProfile();
            playerProfile.setTextures(resolvedProfile.getTextures());
            playerProfile.setProperties(resolvedProfile.getProperties());
            applyProfile(target, playerProfile);

            String finalSkinOwnerName = skinOwnerName;

            if (resolvedProfile.getName() != null) {
                finalSkinOwnerName = resolvedProfile.getName();
            }

            Map<String, Object> commonMap = new HashMap<>(Map.of("skin-owner-name", finalSkinOwnerName));
            commonMap.putAll(MapFormatters.playerFormatter(NetworkPlayer.resolvePlayer(target.getUniqueId())));

            if (sender == target)
                MessageUtils.sendParsedMessage(sender, MessageKey.SKIN_APPLIED_SELF, commonMap);
            else
                MessageUtils.sendParsedMessage(sender, MessageKey.SKIN_APPLIED, commonMap);

            CXYZ.cachedSkins.put(finalSkinOwnerName.toLowerCase(Locale.ROOT),
                    new CXYZ.CachedPlayerProfile(finalSkinOwnerName, resolvedProfile.getTextures(),
                            Set.copyOf(resolvedProfile.getProperties())));

        }, runnable -> Bukkit.getScheduler().runTask(CXYZ.plugin, runnable))
                .exceptionally(ex -> {
                 MessageUtils.sendParsedMessage(sender, MessageKey.COMMAND_UNEXPECTED_FAILURE, Map.of());
                    return null;
                })
        ;
    }

    private static void resetSkin(@Nullable CommandSender sender, @NotNull Player target) {
        org.bukkit.profile.PlayerProfile originalProfile = CXYZ.originalPlayerProfiles.get(target.getUniqueId());

        if (originalProfile != null) {
            applyResetProfile(sender, target, originalProfile.clone());
        }

        else {// If the player was already using a skin before this plugin saw them, resolve
            // their normal profile from Mojang before applying the reset.
            PlayerProfile requestedProfile = Bukkit.createProfile(target.getUniqueId(), target.getName());
            requestedProfile.update().thenAcceptAsync(resolvedProfile -> {
                        CXYZ.originalPlayerProfiles.put(target.getUniqueId(), resolvedProfile.clone());
                        applyResetProfile(sender, target, resolvedProfile);
                    }, runnable -> Bukkit.getScheduler().runTask(CXYZ.plugin, runnable))
                    .exceptionally(ex -> {
                        MessageUtils.sendParsedMessage(sender, MessageKey.COMMAND_UNEXPECTED_FAILURE, Map.of());
                        return null;
                    });
        }


    }

    private static void applyResetProfile(@Nullable CommandSender sender, @NotNull Player target, org.bukkit.profile.PlayerProfile profile) {
        if (!target.isOnline())
            return;

        // Preserve a nickname if the skin is reset after /nick was applied.
        PlayerProfile targetProfile = Bukkit.createProfile(profile.getUniqueId(), target.getPlayerProfile().getName());
        targetProfile.setTextures(profile.getTextures());
        applyProfile(target, targetProfile);
        MessageUtils.sendParsedMessage(sender, MessageKey.SKIN_RESET, Map.of());
    }



    // todo: comment out
    /**
     * Re-register the profile with every client currently tracking the player.
     * setPlayerProfile handles this on Paper, while the hide/show fallback also
     * refreshes clients that have cached the old player-info skin properties.
     */
    public static void applyProfile(Player target, PlayerProfile profile) {
        target.setPlayerProfile(profile);

        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (viewer.equals(target) || !viewer.canSee(target)) {
                continue;
            }

            viewer.hidePlayer(CXYZ.plugin, target);
            viewer.showPlayer(CXYZ.plugin, target);
        }
    }
}
