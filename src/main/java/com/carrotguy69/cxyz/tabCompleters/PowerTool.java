package com.carrotguy69.cxyz.tabCompleters;

import com.carrotguy69.cxyz.CXYZ;
import com.carrotguy69.cxyz.models.db.NetworkPlayer;
import com.carrotguy69.cxyz.other.Logger;
import com.carrotguy69.cxyz.utils.ObjectUtils;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class PowerTool implements TabCompleter {
    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {

        if (!sender.hasPermission("cxyz.powertool")) {
            return List.of();
        }

        NetworkPlayer np = null;
        if (sender instanceof Player) {
            np = NetworkPlayer.resolvePlayer(((Player) sender).getUniqueId());
        }

        List<String> results = new ArrayList<>();
        List<String> options = LocalOnlinePlayer.getUsernames(np);

        if (args.length == 0) {
            return LocalOnlinePlayer.getUsernames(np);
        }

        // same for args.length == 1

        if (args.length == 1) {
            try {
                options = new ArrayList<>(CXYZ.getCommands().keySet());
            }
            catch (ReflectiveOperationException e) {
                options.clear();
            }
        }

        NetworkPlayer target = NetworkPlayer.getPlayerByUsername(args[0]);

        if (args.length > 1 && target != null && target.getPlayer() != null) {
            String sudoCommandLine = ObjectUtils.sliceToString(args, 0);

            if (sudoCommandLine.startsWith("c:")) {
                return List.of();
            }

            List<String> suggestions = CXYZ.commandMap.tabComplete(target.getPlayer(), ObjectUtils.sliceToString(args, 0));

            options = suggestions != null ? suggestions : List.of();
        }
        else if (args.length > 2) {
            options = List.of();
        }

        for (String option : options) {
            if (option.startsWith(args[args.length - 1])) {
                results.add(option);
            }
        }

        if (results.isEmpty() && Arrays.stream(args).noneMatch(s -> List.of("-r", "-l").contains(s))) {
            results.add("-r");
            results.add("-l");
        }

        return results;
    }
}
