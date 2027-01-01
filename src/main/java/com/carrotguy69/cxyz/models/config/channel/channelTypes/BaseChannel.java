package com.carrotguy69.cxyz.models.config.channel.channelTypes;

import com.carrotguy69.cxyz.http.Request;
import com.carrotguy69.cxyz.messages.MessageParser;
import com.carrotguy69.cxyz.models.config.ChatFilterRule;
import com.carrotguy69.cxyz.models.db.NetworkPlayer;
import com.carrotguy69.cxyz.messages.MessageUtils;
import com.carrotguy69.cxyz.other.Logger;
import com.carrotguy69.cxyz.webhook.DiscordWebhook;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.permissions.PermissionDefault;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static com.carrotguy69.cxyz.CXYZ.*;
import static com.carrotguy69.cxyz.CXYZ.gson;
import static com.carrotguy69.cxyz.messages.MessageUtils.formatPlaceholders;

public abstract class BaseChannel {
    public String channelName;
    public String channelPrefix;
    public String chatFormat;
    public String webhookURL;
    public String triggerPrefix;

    public boolean console;
    public boolean ignorable;
    public boolean lockable;
    public boolean locked;
    public boolean readOnly;

    public List<String> aliases;

    public BaseChannel(String name, String prefix, String chatFormat, String webhookURL, String triggerPrefix, boolean console, boolean ignorable, boolean lockable, boolean locked, boolean readOnly, List<String> aliases) {
        this.channelName = name;
        this.channelPrefix = prefix;
        this.chatFormat = chatFormat;
        this.webhookURL = webhookURL;
        this.triggerPrefix = triggerPrefix;
        this.console = console;
        this.ignorable = ignorable;
        this.lockable = lockable;
        this.locked = locked;
        this.readOnly = readOnly;
        this.aliases = aliases;
    }

    protected BaseChannel() {
    }

    public String getName() {
        return channelName;
    }

    public String getPrefix() {
        return channelPrefix;
    }

    public String getChatFormat() {
        return chatFormat;
    }

    public String getWebhookURL() {
        return webhookURL;
    }

    public String getTriggerPrefix() {
        return triggerPrefix;
    }

    public boolean isConsoleEnabled() {
        return console;
    }

    public boolean isIgnorable() {
        return ignorable;
    }

    public boolean isLockable() {
        return lockable;
    }

    public boolean isLocked(){
        return locked;
    }

    public boolean isReadOnly() {
        return readOnly;
    }

    public List<String> getAliases() {
        return aliases;
    }

    /**
     * Returns the canonical permission namespace for this channel.
     * Channel-specific permissions must remain below cxyz.channel so that
     * access and bypass permissions can be managed consistently.
     */
    public String getPermissionNode(String action) {
        return "cxyz.channel." + this.getName().toLowerCase() + "." + action;
    }

    public static void registerChannelPermissions(String channelName, PermissionDefault accessDefault) {
        String prefix = "cxyz.channel." + channelName.toLowerCase();

        registerPermission(prefix, accessDefault);
        registerPermission(prefix + ".lock-bypass", PermissionDefault.OP);
        registerPermission(prefix + ".cooldown-bypass", PermissionDefault.OP);
    }

    public abstract void onChat(AsyncPlayerChatEvent e);

    public abstract void onSelect(NetworkPlayer np);

    public void setChannelName(String channelName) {
        this.channelName = channelName;
    }

    public void setChannelPrefix(String channelPrefix) {
        this.channelPrefix = channelPrefix;
    }

    public void setChatFormat(String chatFormat) {
        this.chatFormat = chatFormat;
    }

    public void setTriggerPrefix(String triggerPrefix) {
        this.triggerPrefix = triggerPrefix;
    }

    public void setWebhookURL(String webhookURL) {
        this.webhookURL = webhookURL;
    }

    public void setConsole(boolean console) {
        this.console = console;
    }

    public void setIgnorable(boolean ignorable) {
        this.ignorable = ignorable;
    }

    public void setLockable(boolean lockable) {
        this.lockable = lockable;
    }

    public void setLocked(boolean locked) {
        this.locked = locked;
    }

    public void setReadOnly(boolean readOnly) {
        this.readOnly = readOnly;
    }

    public void setAliases(List<String> aliases) {
        this.aliases = aliases;
    }

    public boolean isIllegalContent(Player p, String content, Map<String, Object> commonMap) {
        // Evaluates the message using the ChatFilterRules provided for the channel. Returns true if a rule was broken.
        List<ChatFilterRule> rules = ChatFilterRule.getRulesForChannel(this);

        for (ChatFilterRule rule : rules) {
            for (String word : rule.getBlacklistedWords()) {
                if (!content.toLowerCase().contains(word.toLowerCase()))
                    continue;

                if (p.hasPermission("cxyz.chat-filter-bypass." + rule.getName()))
                    continue;

                if (p.hasPermission("cxyz.chat-filter-bypass.*"))
                    continue;

                Logger.log(String.format("%s attempted to send blacklisted word: \"%s\". Dispatching actions...", p.getName(), word));

                // was getting async errors so i wrapped this in a task
                Bukkit.getScheduler().runTask(plugin, () -> {
                    for (String action : rule.getActions()) {
                        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), formatPlaceholders(action, commonMap));
                    }
                });


                return true;
            }
        }

        return false;
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof BaseChannel && Objects.equals(((BaseChannel) obj).channelName.toUpperCase(), this.channelName.toUpperCase());
    }

    public String toString() {

        return "BaseChannel{" +
                "channelName=\"" + channelName + "\", " +
                "channelPrefix=\"" + channelPrefix + "\", " +
                "chatFormat=\"" + chatFormat + "\", " +
                "triggerPrefix=\"" + triggerPrefix + "\", " +
                "console=\"" + console + "\", " +
                "ignorable=" + ignorable + ", " +
                "lockable=" + lockable + ", " +
                "locked=" + locked + ", " +
                "readOnly=" + readOnly + ", " +
                "aliases=" + aliases +
                "}";

    }

    public static List<BaseChannel> getAllChannels() {
        return channels;
    }

    public static List<String> getChannelNames(boolean includeAliases) {
        List<String> results = new ArrayList<>();

        for (BaseChannel channel : getAllChannels()) {
            results.add(channel.getName());
            if (includeAliases)
                results.addAll(channel.getAliases());
        }

        return results;
    }

    public static BaseChannel getChannel(String name) {
        for (BaseChannel channel : getAllChannels()) {
            if (channel.getName().equalsIgnoreCase(name)) {

                return channel;
            }

            for (String alias : channel.getAliases()) {
                if (alias.equalsIgnoreCase(name)) {
                    return channel;
                }
            }
        }

        return null;
    }


    public void sendChannelMessage(String chatFormat, Map<String, Object> formatMap, boolean forwardToOtherServers) {
//        BaseChannel.sendChannelMessage(this, chatFormat, formatMap);

        String stripped = MessageParser.getStrippedText(new MessageParser(chatFormat, formatMap).parse());

        if (this.getWebhookURL() != null && !this.getWebhookURL().isBlank()) {

            DiscordWebhook webhook = new DiscordWebhook(
                    this.getWebhookURL(),
                    ChatColor.stripColor(f(formatPlaceholders(stripped, formatMap)))
            );
            webhook.send();
        }

        if (forwardToOtherServers) {
            Request.postRequest(apiBase + "/send_message", gson.toJson(
                    Map.of(
                            "to_channels", List.of(this.getName()),
                            "content", chatFormat,
                            "format_map", formatMap
                    )
            ));

        }


        else {
            TextComponent component = MessageUtils.createMessage(chatFormat, formatMap);

            for (Player p : Bukkit.getOnlinePlayers()) {
                p.spigot().sendMessage(component);
            }
        }
    }


    // Static functions

    public static void sendChannelMessage(BaseChannel channel, String chatFormat, Map<String, Object> formatMap) {

        for (Player p : Bukkit.getOnlinePlayers()) {
            NetworkPlayer np = NetworkPlayer.resolvePlayer(p.getUniqueId());

            if (np.canAccessChannel(channel) && !np.isMutingChannel(channel)) {
                MessageUtils.sendParsedMessage(p, chatFormat, formatMap);
            }
        }

        if (channel.isConsoleEnabled()) {
            MessageUtils.sendParsedMessage(Bukkit.getConsoleSender(), chatFormat, formatMap);
        }

    }
}
