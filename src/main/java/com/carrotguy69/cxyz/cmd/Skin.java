package com.carrotguy69.cxyz.cmd;

import com.carrotguy69.cxyz.CXYZ;
import com.carrotguy69.cxyz.messages.MessageKey;
import com.carrotguy69.cxyz.messages.MessageUtils;
import com.carrotguy69.cxyz.messages.utils.MapFormatters;
import com.carrotguy69.cxyz.models.db.NetworkPlayer;
import com.carrotguy69.cxyz.utils.CommandUtils;
import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class Skin extends _DisguiseCommand {
    private static final Map<UUID, List<ProfileProperty>> originals = new HashMap<>();
    private static final Map<UUID, CompletableFuture<PlayerProfile>> pending = new HashMap<>();

    public Skin() {
        super("skin");
    }

    public static void onJoin(Player player) {
        originals.put(player.getUniqueId(), textures(player.getPlayerProfile()));

        NetworkPlayer target = NetworkPlayer.resolvePlayer(player.getUniqueId());
        String owner = target.getSkinName();
        if (owner == null || owner.isBlank()) return;
        if (isReset(target, owner)) {
            target.setSkinName(null);
            target.sync();
        } else {
            lookup(null, player, owner);
        }
    }

    public static void onLeave(Player player) {
        pending.remove(player.getUniqueId());
        originals.remove(player.getUniqueId());
    }

    @Override
    void onMissingInput(CommandSender sender, NetworkPlayer target) {
        MessageUtils.sendParsedMessage(sender, MessageKey.MISSING_GENERAL, Map.of("missing-args", "skin-owner"));
    }

    @Override
    void reset(CommandSender sender, NetworkPlayer target) {
        Player player = target.getPlayer();
        pending.remove(player.getUniqueId());
        applyTextures(player, originals.getOrDefault(player.getUniqueId(), List.of()));
        target.setSkinName(null);
        target.sync();
        MessageUtils.sendParsedMessage(sender, MessageKey.SKIN_RESET, Map.of());
    }

    @Override
    void set(CommandSender sender, NetworkPlayer target, String input) {
        lookup(sender, target.getPlayer(), input);
    }

    private static void lookup(@Nullable CommandSender sender, Player player, String owner) {
        UUID id = player.getUniqueId();
        pending.remove(id);
        if (!owner.matches("[A-Za-z0-9_]{1,16}")) {
            if (sender != null) {
                MessageUtils.sendParsedMessage(sender, MessageKey.SKIN_NOT_FOUND, Map.of("skin-owner-name", owner));
            }
            return;
        }

        // Paper may copy an online namesake's properties, including a disguised skin.
        PlayerProfile request = Bukkit.createProfileExact(null, owner);
        request.clearProperties();
        CompletableFuture<PlayerProfile> lookup = request.update();
        pending.put(id, lookup);
        boolean silent = sender == null || CommandUtils.isSilent();

        lookup.whenCompleteAsync((profile, error) -> {
            // A reset, disconnect or newer request supersedes this result.
            if (!pending.remove(id, lookup) || !player.isOnline()) return;
            if (error != null || profile.getTextures().getSkin() == null) {
                if (!silent) {
                    MessageKey message = error == null ? MessageKey.SKIN_NOT_FOUND : MessageKey.COMMAND_UNEXPECTED_FAILURE;
                    MessageUtils.sendParsedMessage(sender, message, Map.of("skin-owner-name", owner));
                }
                return;
            }

            applyTextures(player, textures(profile));
            if (sender == null) return; // Restoring an already saved skin on join.

            NetworkPlayer target = NetworkPlayer.resolvePlayer(id);
            String name = profile.getName() == null ? owner : profile.getName();
            target.setSkinName(name);
            target.sync();
            if (silent) return;

            Map<String, Object> values = new HashMap<>(MapFormatters.playerFormatter(target));
            values.put("skin-owner-name", name);
            MessageKey message = sender == player ? MessageKey.SKIN_APPLIED_SELF : MessageKey.SKIN_APPLIED;
            MessageUtils.sendParsedMessage(sender, message, values);
        }, task -> Bukkit.getScheduler().runTask(CXYZ.plugin, task));
    }

    private static List<ProfileProperty> textures(PlayerProfile profile) {
        return profile.getProperties().stream().filter(property -> property.getName().equals("textures")).toList();
    }

    private static void applyTextures(Player player, List<ProfileProperty> textures) {
        // Read the current profile because the nickname may have changed during lookup.
        PlayerProfile profile = player.getPlayerProfile();
        profile.removeProperty("textures");
        profile.setProperties(textures);
        applyProfile(player, profile);
    }
}
