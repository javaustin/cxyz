package com.carrotguy69.cxyz.models.db;

import com.carrotguy69.cxyz.http.Request;
import com.carrotguy69.cxyz.http.RequestResult;
import com.carrotguy69.cxyz.other.Logger;
import com.carrotguy69.cxyz.utils.TimeUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Objects;
import java.util.HashMap;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import static com.carrotguy69.cxyz.CXYZ.apiBase;
import static com.carrotguy69.cxyz.CXYZ.gson;
import static com.carrotguy69.cxyz.CXYZ.punishmentIDMap;
import static com.carrotguy69.cxyz.CXYZ.punishmentLastID;


public class Punishment {

    private long id;
    private String target_uuid;
    private String target_username;
    private String mod_uuid;
    private String mod_username;
    private String type;
    private long issued_timestamp;
    private long effective_until_timestamp;
    private long expire_timestamp;
    private String reason;
    private int enforced;
    private String editor_mod_uuid;
    private String editor_mod_username;
    private int silent;

    public enum PunishmentType {
        WARN,
        MUTE,
        KICK,
        BAN
    }

    public long getID() {
        return id;
    }

    public String getTargetUUID() {
        return target_uuid;
    }

    public String getTargetUsername() {
        return target_username;
    }

    public String getModUUID() {
        return mod_uuid;
    }

    public String getModUsername() {
        return mod_username;
    }

    public PunishmentType getType() {
        return PunishmentType.valueOf(type);
    }

    public long getIssuedTimestamp() {
        return issued_timestamp;
    }

    public long getEffectiveUntilTimestamp() {
        return effective_until_timestamp;
    }

    public long getExpireTimestamp() {
        return expire_timestamp;
    }

    public String getReason() {
        return reason;
    }

    public boolean isEnforced() {
        return enforced != 0;
    }

    public String getEditorModUUID() {
        return editor_mod_uuid;
    }

    public String getEditorModUsername() {
        return editor_mod_username;
    }

    public boolean isSilent() {
        return silent != 0;
    }

    @Override
    public String toString() {
        return "Punishment{" +
                "id=" + id +
                ",targetUUID=" + target_uuid +
                ",targetUsername=" + target_username +
                ",modUUID=" + mod_uuid +
                ",modUsername=" + mod_username +
                ",type=" + type +
                ",issuedTimestamp=" + issued_timestamp +
                ",effectiveUntilTimestamp=" + effective_until_timestamp +
                ",expireTimestamp=" + expire_timestamp +
                ",reason=" + reason +
                ",enforced=" + enforced +
                ",editorModUUID=" + editor_mod_uuid +
                ",editorModUsername=" + editor_mod_username +
                ",silent=" + isSilent() +
                "}";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;

        if (!(o instanceof Punishment pun))
            return false;

        return Objects.equals(id, pun.id)
                && Objects.equals(target_uuid, pun.target_uuid)
                && Objects.equals(mod_uuid, pun.mod_uuid)
                && Objects.equals(issued_timestamp, pun.issued_timestamp);
    }

    public boolean isPermanent() {
        return effective_until_timestamp == -1;
    }

    public void setID(long id) {
        this.id = id;
    }

    public void setUUID(String uuid) {
        this.target_uuid = uuid;
    }

    public void setTargetUsername(String username) {
        this.target_username = username;
    }

    public void setModUsername(String modUsername) {
        this.mod_username = modUsername;
    }

    public void setModUUID(String modUUID) {
        this.mod_uuid = modUUID;
    }

    public void setType(String type) {
        this.type = type;
    }

    public void setEffectiveUntilTimestamp(long effectiveUntilTimestamp) {
        this.effective_until_timestamp = effectiveUntilTimestamp;
    }

    public void setExpireTimestamp(long expireTimestamp) {
        this.expire_timestamp = expireTimestamp;
    }

    public void setIssuedTimestamp(long issuedTimestamp) {
        this.issued_timestamp = issuedTimestamp;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public void setEnforced(boolean enforced) {
        this.enforced = (enforced ? 1 : 0);
    }

    public void setEditorMod(NetworkPlayer np) {
        setEditorModUUID(np.getUUID().toString());
        setEditorModUsername(np.getUsername());
    }

    public void setEditorModUUID(String editorModUUID) {
        this.editor_mod_uuid = editorModUUID;
    }

    public void setEditorModUsername(String username) {
        this.editor_mod_username = username;
    }

    public void setSilent(boolean value) {
        this.silent = value ? 1 : 0;
    }

    public CompletableFuture<RequestResult> set() {
        punishmentIDMap.put(this.getID(), this);

        Map<String, Object> body = new HashMap<>();
        body.put("punishment", this);
        // Hassle-free "wrapper" ^

        return Request.postRequest(apiBase + "/punishment/set", gson.toJson(body));
    }

    public void edit() {
        punishmentIDMap.put(this.getID(), this);

        Map<String, Object> body = new HashMap<>();
        body.put("punishment", this);
        // Hassle-free "wrapper" ^

        Request.postRequest(apiBase + "/punishment/edit", gson.toJson(body));
    }

    public void delete() {
        punishmentIDMap.remove(this.getID(), this);

        Request.postRequest(apiBase + "/punishment/delete", gson.toJson(Map.of("id", this.id)));
    }

    // Static methods
    public static Punishment getLastGlobalPunishment() {
        List<Punishment> punishments = punishmentIDMap.values().stream()
                .sorted(
                        Comparator.comparingLong(Punishment::getIssuedTimestamp)
                        .thenComparing(Punishment::getID)
                )
                .collect(Collectors.toList());

        if (punishments.isEmpty()) {
            Logger.warning("No previous punishments were detected by the API. If you haven't assigned punishments on this server before, or all of them had been cleared, you can safely ignore this message.");
            return null;
        }

        Logger.debugPunishment(punishments.toString());

        return punishments.getLast();
    }

    public static List<Punishment> getAllPunishments() {
        return punishmentIDMap.values().stream()
                .sorted(
                        Comparator.comparingLong(Punishment::getIssuedTimestamp)
                                .thenComparing(Punishment::getID)
                )
                .collect(Collectors.toList());
    }

    // This is our best guesstimate of the last global punishment ID
    public static long guessNextID() {
        Punishment lastPunishment = getLastGlobalPunishment();

        if (lastPunishment == null || lastPunishment.getID() < punishmentLastID) {
            Logger.debugPunishment("Guessing punishment ID.");
            return punishmentLastID + 1;
        }

        return lastPunishment.getID() + 1;
    }

    public static List<Punishment> getPlayerPunishments(NetworkPlayer np) {
        List<Punishment> list = new ArrayList<>();

        for (Map.Entry<Long, Punishment> entry : punishmentIDMap.entrySet()) {
            if (Objects.equals(entry.getValue().getTargetUUID(), np.getUUID().toString())) {
                list.add(entry.getValue());
            }
        }

        return list;
    }

    public static List<Punishment> getActivePunishments(NetworkPlayer np, PunishmentType type) {

        Collection<Punishment> playerPunishments = getPlayerPunishments(np);

        List<Punishment> res = new ArrayList<>();

        for (Punishment punishment : playerPunishments) {
            if ((punishment.getEffectiveUntilTimestamp() > TimeUtils.unixTimeNow() || punishment.isPermanent()) && punishment.isEnforced() && punishment.getType() == type) { // -1 Resembles a permanent ban
                res.add(punishment);
            }
        }

        return res;
    }

    public static Punishment getActivePunishment(NetworkPlayer np, PunishmentType type) {
        Optional<Punishment> latest = getActivePunishments(np, type)
                .stream().max(Comparator.comparingLong(Punishment::getIssuedTimestamp));


        return latest.orElse(null);
    }


}
