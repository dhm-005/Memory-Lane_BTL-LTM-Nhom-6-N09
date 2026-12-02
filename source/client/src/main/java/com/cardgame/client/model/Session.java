package com.cardgame.client.model;

import com.cardgame.client.util.TerminalLog;

/** Client-side snapshot of the authenticated account and current room. */
public final class Session {
    public int userId = -1;
    public String username = "";
    public String displayName = "";
    public String roomId = "";
    public boolean loggedIn;
    public int coins = 50;
    public int rankingPoints;

    public void clear() {
        userId = -1;
        loggedIn = false;
        username = "";
        displayName = "";
        roomId = "";
        coins = 50;
        rankingPoints = 0;
        TerminalLog.log("UI/STATE", "Session reset");
    }
}
