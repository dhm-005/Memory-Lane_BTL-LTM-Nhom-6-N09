package com.cardgame.client.controller;

import com.cardgame.client.network.ProtocolMessageType;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;
import com.cardgame.client.util.Json;
import com.cardgame.client.model.RoomInfo;
import com.cardgame.client.view.MainFrame;
import com.cardgame.client.view.components.CardTile;
import com.cardgame.client.view.dialogs.*;
import javax.swing.*;
import java.awt.*;
import java.util.Arrays;
import static com.cardgame.client.view.MainFrame.*;
import static com.cardgame.client.view.UiTheme.*;

public final class DataResponseHandler {
    private DataResponseHandler() {}

    public static void handle(MainFrame owner, ObjectNode m) {
        String type = Json.str(m, "type");
        switch (type) {
            case ProtocolMessageType.HISTORY -> {
                if (m.get("items") instanceof ArrayNode items) {
                    owner.updateDataPage("history", items, new String[]{
                        "opponent","score","result","coinChange","ended"
                    });
                }
            }
            case ProtocolMessageType.LEADERBOARD -> {
                if (m.get("items") instanceof ArrayNode items) {
                    owner.updateDataPage("leaderboard", items, new String[]{
                        "username","points","wins","winRate"
                    });
                }
            }
            case ProtocolMessageType.SOLO_LEADERBOARD -> {
                if (m.get("items") instanceof ArrayNode items) {
                    owner.updateDataPage("soloLeaderboard", items, new String[]{
                        "username","bestLevel","achievement","bestTime"
                    });
                }
            }
            case ProtocolMessageType.CARD_COLLECTION -> {
                if (m.get("cards") instanceof ArrayNode cards) owner.updateCollection(cards);
            }
        }
    }
}
