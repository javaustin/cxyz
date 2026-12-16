package com.carrotguy69.cxyz.events.custom;

import com.carrotguy69.cxyz.events.custom.base.Event;
import com.carrotguy69.cxyz.models.db.NetworkPlayer;

import java.util.Objects;

/**
 * Fired after a player's nickname changes, including when it is reset
 * to the player's original name.
 */
public final class NicknameUpdateEvent implements Event {

    private final NetworkPlayer player;
    private final String previousNickname;

    /**
     * @param player the affected player; must not be {@code null}
     * @param previousNickname the nickname before the update; may be
     *                         {@code null} if the player had no nickname
     */
    public NicknameUpdateEvent(NetworkPlayer player, String previousNickname) {
        this.player = Objects.requireNonNull(player, "player");
        this.previousNickname = previousNickname;
    }

    public NetworkPlayer getPlayer() {
        return player;
    }

    public String getPreviousNickname() {
        return previousNickname;
    }
}
