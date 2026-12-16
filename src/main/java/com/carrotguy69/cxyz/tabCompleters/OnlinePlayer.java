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

import static com.carrotguy69.cxyz.CXYZ.users;

public class OnlinePlayer implements TabCompleter {

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String s, @NotNull String[] args) {
    //      Returns options for the first argument in a given command.
    //      The options must be visible to that given player. So they must be online and unvanished OR vanished and under the senders rank hierarchy.
        Player p;
        NetworkPlayer np = null;

        if (sender instanceof Player) {
            p = (Player) sender;
            np = NetworkPlayer.resolvePlayer(p.getUniqueId());
        }

        List<String> visibleUsernames = getVisibleUsernames(sender, np);
        if (np != null) {
            visibleUsernames.remove(np.getUsername());
            visibleUsernames.remove(np.getDisplayName());
        }

        if (args.length == 0) {
            return visibleUsernames;
        }

        if (args.length == 1) {
            List<String> results = new ArrayList<>();

            for (String username : visibleUsernames) {
                if (username.toLowerCase().startsWith(args[0].toLowerCase())) {
                    results.add(username);
                }
            }

            return results;
        }

        else {
            return List.of();
        }

    }

    public static List<String> getVisibleUsernames(CommandSender sender, NetworkPlayer np) {
        List<String> visibleUsernames = new ArrayList<>();


        for (NetworkPlayer user : users.values()) {
            if (!user.isOnline())
                continue;

            if (!(sender instanceof Player) || np == null) {
                // console is entitled to see all usernames
                visibleUsernames.add(user.getDisplayName());
                if (!user.getDisplayName().equalsIgnoreCase(user.getUsername()))
                    visibleUsernames.add(user.getUsername());
            }

            else {
                if (user.isVisibleTo(np)) {
                    visibleUsernames.add(user.getDisplayName());

                    // comment in favor of nickname disguises
//                    if (!user.getDisplayName().equalsIgnoreCase(user.getUsername()))
//                        visibleUsernames.add(user.getUsername());
                }
            }
        }

        visibleUsernames.sort(String.CASE_INSENSITIVE_ORDER);

        return visibleUsernames;
    }
}
