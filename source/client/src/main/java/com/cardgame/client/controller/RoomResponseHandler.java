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

public final class RoomResponseHandler {
    private RoomResponseHandler() {}

    private static String escapeHtml(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }

    public static void handle(MainFrame owner, ObjectNode m) {
        String type = Json.str(m, "type");
        switch (type) {
            case ProtocolMessageType.ROOMS -> {
                owner.roomModel.clear();
                owner.availableRooms.clear();
                ArrayNode a = m.get("rooms") instanceof ArrayNode array ? array : null;
                if(a!=null) for(JsonNode el:a){
                    ObjectNode x=(ObjectNode) el;
                    RoomInfo room=new RoomInfo(Json.str(x,"roomId"),Json.str(x,"host"),Json.integer(x,"players",1));
                    owner.availableRooms.add(room);
                    owner.roomModel.addElement(room.displayText());
                }
            }
            case ProtocolMessageType.LOBBY_UPDATE -> {
                if(owner.session.loggedIn && "lobby".equals(owner.currentPage)) owner.send(ProtocolMessageType.LIST_ROOMS);
            }
            case ProtocolMessageType.ROOM_JOINED -> {
                owner.session.roomId=Json.str(m,"roomId");
                owner.roomLabel.setText("Mã phòng: "+owner.session.roomId);
                owner.readyButton.setEnabled(true);
                owner.readyButton.setText("SẴN SÀNG");
                owner.waitingPlayersLabel.setText("Đang chờ người chơi tham gia...");
                owner.showPage("waiting");
            }
            case ProtocolMessageType.ROOM_STATE -> {
                String p1 = Json.str(m, "player1");
                String p2 = Json.str(m, "player2");

                if (p2.isBlank()) {
                    RpsDialog.closeActive();
                    OrderChoiceDialog.closeActive();
                    CardPurchaseDialog.closeActive();
                }

                boolean r1 = m.has("ready1") && m.get("ready1").asBoolean();
                boolean r2 = m.has("ready2") && m.get("ready2").asBoolean();

                owner.waitingPlayersLabel.setHorizontalAlignment(SwingConstants.CENTER);

                String p1Html = escapeHtml(p1);
                String p2Html = escapeHtml(p2);
                owner.waitingPlayersLabel.setText(
                    "<html><div style='text-align:center;'>"
                    + "<span style='font-family:Segoe UI;'>"
                    + (p1Html.isBlank() ? "Đang chờ" : p1Html)
                    + "</span>"
                    + (r1 ? " <span style='font-family:Segoe UI Symbol;'>✔</span>" : "")
                    + " &nbsp;&nbsp; | &nbsp;&nbsp; "
                    + "<span style='font-family:Segoe UI;'>"
                    + (p2Html.isBlank() ? "Đang chờ đối thủ" : p2Html)
                    + "</span>"
                    + (r2 ? " <span style='font-family:Segoe UI Symbol;'>✔</span>" : "")
                    + "</div></html>"
                );

                owner.waitingPlayersLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));

                boolean mine = owner.session.username.equals(p1)
                        ? r1
                        : owner.session.username.equals(p2) && r2;

                owner.readyButton.setText(mine ? "BỎ SẴN SÀNG" : "SẴN SÀNG");

                boolean both = r1 && r2;
                owner.readyButton.setEnabled(!both);

                if (both) {
                    owner.readyButton.setText("CẢ HAI ĐÃ SẴN SÀNG");
                }
            }
            case ProtocolMessageType.ROOM_CANCELLED, ProtocolMessageType.ROOM_LEFT -> {
                RpsDialog.closeActive();
                OrderChoiceDialog.closeActive();
                CardPurchaseDialog.closeActive();
                CardUseDialog.closeActive();
                if (!owner.session.loggedIn) {
                    owner.session.roomId = "";
                    return;
                }
                owner.session.coins=Json.integer(m,"coins",owner.session.coins);
                if(owner.coinLabel!=null)owner.coinLabel.setText("Xu: "+owner.session.coins);
                String reason=Json.str(m,"reason");
                if(!reason.isBlank())owner.popup(reason);
                owner.session.roomId="";
                owner.showPage("lobby");
                owner.send(ProtocolMessageType.LIST_ROOMS);
            }
        }
    }
}
