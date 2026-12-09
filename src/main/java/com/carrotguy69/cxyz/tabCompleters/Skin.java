package com.carrotguy69.cxyz.tabCompleters;

import com.carrotguy69.cxyz.models.db.NetworkPlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class Skin implements TabCompleter {

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String s, @NotNull String[] args) {
    // Mostly a clone of LocalOnlinePlayer

    //      Returns options for the first argument in a given command.
    //      The options must be visible to that given player. So they must be online and unvanished OR vanished and under the senders rank hierarchy.
        Player p;
        NetworkPlayer np = null;

        if (sender instanceof Player) {
            p = (Player) sender;
            np = NetworkPlayer.resolvePlayer(p.getUniqueId());
        }

        List<String> visibleUsernames = LocalOnlinePlayer.getUsernames(np);

        if (np != null) {
            visibleUsernames.remove(np.getUsername());
            visibleUsernames.remove(np.getDisplayName());
        }

        if (args.length == 1 && "reset".startsWith(args[0].toLowerCase())) {
            return List.of("reset");
        }

        if (args.length == 2) {
            List<String> results = new ArrayList<>();

            for (String username : visibleUsernames) {
                if (username.toLowerCase().startsWith(args[1].toLowerCase())) {
                    results.add(username);
                }
            }

            return results;
        }

        else {
            return List.of();
        }

    }

}
