package com.carrotguy69.cxyz.models.db;

import com.carrotguy69.cxyz.http.Request;
import com.carrotguy69.cxyz.utils.TimeUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Objects;

import static com.carrotguy69.cxyz.CXYZ.*;

public class PartyInvite {

    // Don't set to final
    private String inviter;
    private String recipient;
    private long expire_timestamp;


    public PartyInvite(String inviter, String recipient, long expireTimestamp) {
        this.inviter = inviter;
        this.recipient = recipient;
        this.expire_timestamp = expireTimestamp;
    }

    public void delete() {
        Request.postRequest(apiBase + "/party_invite/delete", gson.toJson(Map.of("inviter", inviter, "recipient", recipient, "expireTimestamp", expire_timestamp)));
    }

    public void create() {
        Request.postRequest(apiBase + "/party_invite/create", gson.toJson(Map.of("inviter", inviter, "recipient", recipient, "expireTimestamp", expire_timestamp)));
    }

    public NetworkPlayer getInviter() {
        return NetworkPlayer.resolvePlayer(UUID.fromString(inviter));
    }

    public NetworkPlayer getRecipient() {
        return NetworkPlayer.resolvePlayer(UUID.fromString(recipient));
    }

    public UUID getInviterUUID() {
        return UUID.fromString(inviter);
    }

    public UUID getRecipientUUID() {
        return UUID.fromString(recipient);
    }

    public long getExpireTimestamp() {
        return this.expire_timestamp;
    }

    public static PartyInvite getLastInvite(NetworkPlayer inviter, NetworkPlayer recipient) {
        // This assumes all of our network players should be initialized already.

        Collection<PartyInvite> invites = partyInvites.get(inviter.getUUID());
        PartyInvite lastInvite = null;

        for (PartyInvite invite : invites) {
            if (lastInvite == null) {
                // This means we can't compare our new invite with the lastInvite.
                // So once we get a valid invite that is not expired, we will set that as our last invite.

                lastInvite = invite; // <-- This value should never be null
            }

            else {
                // This means that the last invite is something we can compare the current invite (in the iterator) to.
                // So we can effectively sort it and replace it if our iterator one is more recent.
                if (lastInvite.getExpireTimestamp() < invite.getExpireTimestamp() && invite.getRecipient().getUUID().equals(recipient.getUUID())) {
                    // If the iterator invite has a later timestamp than the lastInvite, and the recipient matches the argument in the function. -> To get the most recent

                    lastInvite = invite;
                }

            }
        }

        // Finally, we will check that our timestamp not is expired, and our inviter and recipient matches the top parameters.
        if (lastInvite != null && lastInvite.getRecipientUUID().equals(recipient.getUUID()) && lastInvite.getInviterUUID().equals(inviter.getUUID()) && lastInvite.getExpireTimestamp() > TimeUtils.unixTimeNow()) {
            return lastInvite;
        }

        else {
            return null;
        }
    }

    public static void deletePartyInvite(UUID senderUUID, UUID recipientUUID) {

        List<Map.Entry<UUID, PartyInvite>> toRemove = new ArrayList<>();

        for (Map.Entry<UUID, PartyInvite> entry : partyInvites.entries()) {
            if (entry.getKey().equals(senderUUID) && entry.getValue().getRecipientUUID().equals(recipientUUID)) {
                toRemove.add(entry);
            }
        }

        for (Map.Entry<UUID, PartyInvite> entry : toRemove) {
            partyInvites.remove(entry.getKey(), entry.getValue());
        }

    }

    @Override
    public String toString() {
        return "PartyInvite{" +
                "inviter='" + inviter + '\'' +
                ", recipient='" + recipient + '\'' +
                ", expireTimestamp=" + expire_timestamp +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;

        if (!(o instanceof PartyInvite))
            return false;

        PartyInvite inv = (PartyInvite) o;

        return Objects.equals(inviter, inv.inviter)
                && Objects.equals(recipient, inv.recipient)
                && expire_timestamp == inv.expire_timestamp;
    }

}
