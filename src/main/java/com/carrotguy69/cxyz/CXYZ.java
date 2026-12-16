package com.carrotguy69.cxyz;

import com.carrotguy69.cxyz.events.bukkit.CloseInventoryEvent;
import com.carrotguy69.cxyz.events.bukkit.CommandPreprocessEvent;
import com.carrotguy69.cxyz.http.Listener;
import com.carrotguy69.cxyz.http.Request;
import com.carrotguy69.cxyz.models.config.Announcement;
import com.carrotguy69.cxyz.models.config.ChatFilterRule;
import com.carrotguy69.cxyz.models.config.cooldowns.ChatCooldownRule;
import com.carrotguy69.cxyz.models.config.cooldowns.CommandCooldownRule;
import com.carrotguy69.cxyz.models.config.PlayerRank;
import com.carrotguy69.cxyz.models.config.channel.channelTypes.BaseChannel;
import com.carrotguy69.cxyz.models.config.cosmetics.Cosmetic;
import com.carrotguy69.cxyz.models.config.shorthand.Shorthand;
import com.carrotguy69.cxyz.models.db.FriendRequest;
import com.carrotguy69.cxyz.models.db.GameStat;
import com.carrotguy69.cxyz.models.db.Message;
import com.carrotguy69.cxyz.models.db.NetworkPlayer;
import com.carrotguy69.cxyz.models.db.Party;
import com.carrotguy69.cxyz.models.db.PartyInvite;
import com.carrotguy69.cxyz.models.db.Punishment;
import com.carrotguy69.cxyz.other.Constants;
import com.carrotguy69.cxyz.other.Logger;
import com.carrotguy69.cxyz.other.Startup;
import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.Multimap;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.destroystokyo.paper.profile.ProfileProperty;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandMap;
import org.bukkit.command.SimpleCommandMap;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.profile.PlayerTextures;
import org.bukkit.profile.PlayerProfile;
import org.bukkit.scheduler.BukkitRunnable;
import net.kyori.adventure.text.Component;

import java.io.IOException;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static com.carrotguy69.cxyz.events.bukkit.ChatEvent.handleChat;
import static com.carrotguy69.cxyz.events.bukkit.ClickInventoryEvent.onClick;
import static com.carrotguy69.cxyz.events.bukkit.DragInventoryEvent.onDrag;
import static com.carrotguy69.cxyz.events.bukkit.DropEvent.onDrop;
import static com.carrotguy69.cxyz.events.bukkit.FishEvent.onFish;
import static com.carrotguy69.cxyz.events.bukkit.InteractEvent.onInteract;
import static com.carrotguy69.cxyz.events.bukkit.JoinEvent.onJoin;
import static com.carrotguy69.cxyz.events.bukkit.LeaveEvent.onLeave;
import static com.carrotguy69.cxyz.events.bukkit.PreJoinEvent.onPreJoin;
import static com.carrotguy69.cxyz.events.bukkit.ProjectileEvent.onProjectile;
import static com.carrotguy69.cxyz.other.Startup.startEndpoints;
import static com.carrotguy69.cxyz.other.Tasks.createAnnouncementTasks;

public final class CXYZ extends JavaPlugin implements org.bukkit.event.Listener {
    public static CXYZ plugin;

    public static FileConfiguration configYaml;

    public static String apiIdentifier;
    public static String apiBase;
    public static String apiSecret;
    public static int requestTimeoutMillis;

    public static String thisServer;
    public static String thisSecret;
    public static int httpPort;

    public static Map<UUID, NetworkPlayer> users = new ConcurrentHashMap<>();

    public static List<String> uuids = new ArrayList<>();
    public static List<String> usernames = new ArrayList<>();

    public static Map<Long, Punishment> punishmentIDMap = new ConcurrentHashMap<>(); // This is the real unique map that stores all punishments.
    public static Map<UUID, Party> parties = new ConcurrentHashMap<>(); // <Owner, Party>
    public static Multimap<UUID, FriendRequest> friendRequests = ArrayListMultimap.create(); // The UUID is the sender (the one who sent the friend request)
    public static Multimap<UUID, PartyInvite> partyInvites = ArrayListMultimap.create(); // The UUID is the sender (the one who sent the invite)
    public static Multimap<UUID, Message> messageMap = ArrayListMultimap.create(); // UUID in the message map represents the recipient UUID (kind of backwards, but allows the recipient to get all their messages quickly).
    public static Multimap<UUID, GameStat> statUUIDMap = ArrayListMultimap.create();

    public static PlayerRank defaultRank;
    public static List<Shorthand> shorthandCommands = new ArrayList<>();
    public static List<BaseChannel> channels = new ArrayList<>();
    public static List<Cosmetic> cosmetics = new ArrayList<>();
    public static List<String> servers = new ArrayList<>();
    public static List<PlayerRank> ranks = new ArrayList<>();
    public static List<ChatFilterRule> chatFilterRules = new ArrayList<>();
    public static List<Announcement> announcements = new ArrayList<>();
    public static List<CommandCooldownRule> perCommandCooldownRules = new ArrayList<>();
    public static List<ChatCooldownRule> chatCooldownRules = new ArrayList<>();

    public static CommandCooldownRule globalCooldownRules = null;

    public static List<String> cooldownExemptCommands = new ArrayList<>();
    public static List<String> enabledDebugs = new ArrayList<>();
    public static List<String> muteRestrictions = new ArrayList<>();
    public static List<Cosmetic.CosmeticType> enabledCosmeticTypes = new ArrayList<>();

    public static Map<String, String> colorMap = new HashMap<>();
    public static Map<UUID, Long> lastMessage = new HashMap<>();
    public static Map<UUID, Long> lastCommand = new ConcurrentHashMap<>();
    public static Map<UUID, Map<String, Long>> lastCommandByLine = new ConcurrentHashMap<>();

    // Stores by lowercase username (not case-correct), and contains an object with the correct username and textures
    public static Map<String, CachedPlayerProfile> cachedSkins = new HashMap<>();
    public static Map<UUID, PlayerProfile> originalPlayerProfiles = new HashMap<>();

    // A class for storing textures for the cachedSkins hashmap. Contains the case-correct username and textures
    public record CachedPlayerProfile(String trueUsername, PlayerTextures textures,
                                      Set<ProfileProperty> properties) {}

    public static int punishmentSeq = 0;
    public static int partyInvitesExpireAfter;
    public static int partyAutoKickAfter;

    public static int friendRequestsExpireAfter;
    public static int partyMaxSize;

    public static String timezone;

    public static String dateFormat;
    public static String dateShortFormat;
    public static String timeFormat;
    public static String timeShortFormat;

    public static String permanentString;

    public static String playerDefaultListName;
    public static String playerDefaultDisplayName;
    public static String playerJoinMessage;
    public static String playerLeaveMessage;

    public static Listener listener;

    public static List<Integer> taskIDs = new ArrayList<>(); // Any task that uses a timer must be able to be canceled on disable.

    public static Gson gson = new GsonBuilder().disableHtmlEscaping().serializeNulls().create();

    public static Map<String, Boolean> initializedMap = new HashMap<>();

    public static boolean isInitialized() {
        for (Map.Entry<String, Boolean> entry : initializedMap.entrySet()) {
            if (entry.getValue() == false) {
                return false;
            }
        }
        return true;
    }

    public static String f(String s) {
        return ChatColor.translateAlternateColorCodes('&', s);
    }

    public static boolean chatFilterEnabled = false;
    public static boolean partiesEnabled = false;

    public static CommandMap commandMap = null;

    public static FileConfiguration cosmeticsYML = null;
    public static FileConfiguration msgYML = null;

    public static Random random = new Random();

    public static boolean shutdownFlag = false;


    /*

    [🔥] v1.1 UPDATE:
    - Table shipments should be split up into pages (the plugin doesn't know how many pages, so it's up to the API to send all the data we need). We shouldn't have to modify any code plugin-side
    - Enable Cosmetics w/ full GUI support
    - Rank up notifications (public or private) (including if a new cosmetic is available).
    - Ping sound to a player when their name is mentioned in the chat
    - On hover: "View Player". On click: open gui. options (player info, add friend, message player, invite to party, warp to server)
    - Figure out how to restrict certain non-command-based features to ranked users (like in MessageSend.sendMessage(), the color is stripped for non default users, add some functionality!)
    - A /color command that changes your name color (like in that one Skeppy video)
    - More detailed & sensible logging (goal: for each module, can we understand its life cycle just from reading logs)
    - A way to convert RGB colors to legacy colors (for hover, tab text)
    - Quest system with Quest NPC. Awards coins/xp on completion of quests. There should be only a select amount of quests available to a player weekly - and they should be generated uniquely to the player.
    - GUI for punishments:
        - player directory (like a creative inventory with a search bar? cycle through players with that string name)
        - duration menu - predefined durations (maybe drop and make reasons paired with durations)
        - reason menu - predefined reasons
    - Queued message system
       Add queued_messages column in DB table.
       NP.addQueuedMessage(String)
       removeQueuedMessage(int index)
       Queued messages should remain in original order. FIFO but enforced with an SQL friendly datatype/converter
       Mass functions to add/remove queued messages.
       Mass remove should remove the message by its content.
       {player} placeholder should be used and formatted at send time
   */

    public static CommandMap getCommandMap() {
        try {
            PluginManager pm = Bukkit.getPluginManager();

            Field field = findField(pm.getClass(), "commandMap");
            field.setAccessible(true);

            CommandMap map = (CommandMap) field.get(pm);

            if (map == null) {
                throw new IllegalStateException("CommandMap is null");
            }

            return map;

        } catch (Exception e) {
            throw new RuntimeException("Failed to access CommandMap", e);
        }
    }

    private static Field findField(Class<?> type, String name) throws NoSuchFieldException {
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            try {
                return current.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
                // The field may be declared on a superclass of the server's plugin manager.
            }
        }
        throw new NoSuchFieldException(name);
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Command> getCommands() throws ReflectiveOperationException {
        Field f = SimpleCommandMap.class.getDeclaredField("knownCommands");
        f.setAccessible(true);
        return (Map<String, Command>) f.get(commandMap);
    }

    public static void registerPermission(String node, PermissionDefault permissionDefault) {
        if (Bukkit.getPluginManager().getPermission(node) != null)
            return;

        Permission permission = new Permission(node);
        permission.setDefault(permissionDefault);
        Bukkit.getPluginManager().addPermission(permission);
    }

    @Override
    public void onEnable() {
        plugin = JavaPlugin.getPlugin(CXYZ.class);
        shutdownFlag = false;

        saveDefaultConfig();
        reloadConfig();

        getConfig().options().copyDefaults(true); // Copies default values (values that are not set by user.) Keep this as it will be useful for version changes.

        saveConfig();

        commandMap = getCommandMap();

        Constants.loadConstants();

        Startup.doThings();


        try {
            startEndpoints();
        }
        catch (IOException e) {
            throw new RuntimeException(e);
        }

        initializedMap.put("users", false);
        initializedMap.put("parties", false);
        initializedMap.put("partyInvites", false);
        initializedMap.put("messages", false);
        initializedMap.put("punishments", false);
        initializedMap.put("friendRequests", false);
        initializedMap.put("gameStats", false);

        Logger.info("🔁 Requesting cached data from API...");
        Bukkit.getScheduler().runTaskLater(plugin, Startup::requestCacheShipments, 1L);

        // Maybe should wait until far later, but need to account for plugin restarts with plugman.
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) {
                onJoin(new PlayerJoinEvent(p, Component.empty()));
            }
        }, 1L);

        int id = new BukkitRunnable() {public void run() {
            if (isInitialized()) {
                this.cancel();
            }

            else {
                Logger.info(String.format("[⚠️] Missing tables from API (%s). Retrying cache request...", initializedMap));
                Bukkit.getScheduler().runTaskLater(plugin, Startup::requestCacheShipments, 1L);
            }

        }}.runTaskTimer(plugin, 200L, 10 * 20).getTaskId();
        taskIDs.add(id);

        createAnnouncementTasks();
    }

    @Override
    public void onDisable() {
        shutdownFlag = true;

        if (thisServer != null) {
            Request.postRequest(apiBase + "/mark_offline", gson.toJson(Map.of("server", thisServer)));
        }

        for (Player p : Bukkit.getOnlinePlayers()) {
            onLeave(new PlayerQuitEvent(p, Component.empty(), PlayerQuitEvent.QuitReason.KICKED));
            p.kickPlayer("");
        }

        if (listener != null) {
            listener.stop();
            listener = null;
        }

        for (int n : taskIDs) {
            Bukkit.getScheduler().cancelTask(n);
        }

        try {
            if (commandMap instanceof SimpleCommandMap) {
                SimpleCommandMap simpleMap = (SimpleCommandMap) commandMap;

                Field knownCommandsField = SimpleCommandMap.class.getDeclaredField("knownCommands");
                knownCommandsField.setAccessible(true);

                @SuppressWarnings("unchecked")
                Map<String, Command> knownCommands = (Map<String, Command>) knownCommandsField.get(simpleMap);

                for (Command cmd : knownCommands.values()) {
                    cmd.unregister(simpleMap);
                    knownCommands.values().removeIf(c -> c == cmd);
                }
            }
        } catch (Exception ex) {
            Logger.logStackTrace(ex);
        }

        Bukkit.getScheduler().cancelTasks(plugin);

        Logger.log("Goodbye world!");
    }

    @org.bukkit.event.EventHandler
    public void onPlayerJoin(PlayerJoinEvent e) {
        onJoin(e);
    }

    @org.bukkit.event.EventHandler
    public void onPlayerPreJoin(AsyncPlayerPreLoginEvent e) {
        onPreJoin(e);
    }

    @org.bukkit.event.EventHandler
    public void onPlayerQuit(PlayerQuitEvent e) {
        if (shutdownFlag) {
            return;
        }

        onLeave(e);
    }

    @org.bukkit.event.EventHandler
    public void onAsyncPlayerChat(AsyncPlayerChatEvent e) {
        handleChat(e);
    }

    @org.bukkit.event.EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        onInteract(event);
    }

    @org.bukkit.event.EventHandler
    public void onPlayerFish(PlayerFishEvent event) {
        onFish(event);
    }

    @org.bukkit.event.EventHandler
    public void onPlayerDropItem(PlayerDropItemEvent event) {
        onDrop(event);
    }

    @org.bukkit.event.EventHandler
    public void onInventoryClickEvent(InventoryClickEvent event) {
        onClick(event);
    }

    @org.bukkit.event.EventHandler
    public void onProjectileThrow(ProjectileLaunchEvent event) {
        onProjectile(event);
    }

    @org.bukkit.event.EventHandler
    public void onInventoryClose(InventoryDragEvent event) {
        onDrag(event);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        CloseInventoryEvent.onClose(event);
    }

    @EventHandler
    public void onCommand(PlayerCommandPreprocessEvent event) {
        CommandPreprocessEvent.onCommand(event);
    }
}
