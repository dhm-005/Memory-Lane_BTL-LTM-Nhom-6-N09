package com.cardgame.client.controller;

import com.cardgame.client.network.ProtocolMessageType;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;
import com.cardgame.client.util.Json;
import com.cardgame.client.model.RoomInfo;
import com.cardgame.client.view.MainFrame;
import com.cardgame.client.view.LoginPanel;
import com.cardgame.client.view.RegisterPanel;
import com.cardgame.client.view.LobbyPanel;
import com.cardgame.client.view.components.CardTile;
import com.cardgame.client.view.dialogs.*;
import javax.swing.*;
import java.awt.*;
import java.util.Arrays;
import static com.cardgame.client.view.MainFrame.*;
import static com.cardgame.client.view.UiTheme.*;

public final class AuthResponseHandler {
    private AuthResponseHandler() {}

    public static void handle(MainFrame owner, ObjectNode m) {
        String type = Json.str(m, "type");
        switch (type) {
            case ProtocolMessageType.SESSION_REPLACED -> owner.handleSessionReplaced(Json.str(m, "message"));
            case ProtocolMessageType.LOGIN_FAILED -> {
                // Lỗi xác thực có loại phản hồi riêng để luôn hiện rõ trên form đăng nhập.
                if (owner.loginButton != null) owner.loginButton.setEnabled(true);
                if (!"login".equals(owner.currentPage)) owner.showPage("login");
                LoginPanel.showError(Json.str(m, "message"));
            }
            case ProtocolMessageType.ERROR -> {
                if (owner.soloAwaitingServer) {
                    owner.soloAwaitingServer = false;
                    owner.setupSoloLevel();
                }
                if (owner.loginButton != null) owner.loginButton.setEnabled(true);
                if (owner.registerButton != null) owner.registerButton.setEnabled(true);
                // Lỗi đăng nhập/đăng ký hiện ngay trên form (màu đỏ); các màn khác vẫn dùng hộp thoại
                if ("login".equals(owner.currentPage)) LoginPanel.showError(Json.str(m, "message"));
                else if ("register".equals(owner.currentPage)) RegisterPanel.showError(Json.str(m, "message"));
                else owner.popup(Json.str(m, "message"));
            }
            case ProtocolMessageType.PASSWORD_CHANGED -> owner.popup("Đổi mật khẩu thành công.");
            case ProtocolMessageType.LOGIN_OK -> {
                if (owner.loginButton != null) owner.loginButton.setEnabled(true);
                if (owner.registerButton != null) owner.registerButton.setEnabled(true);
                owner.session.clear();
                owner.session.userId = Json.integer(m, "userId", -1);
                owner.session.loggedIn = true;
                owner.session.username = Json.str(m, "username");
                String displayName = Json.str(m, "displayName");
                owner.session.displayName = displayName.isBlank()
                        ? owner.session.username : displayName;
                owner.session.coins = Json.integer(m, "coins", 50);
                owner.session.rankingPoints = Json.integer(m, "points", 0);
                com.cardgame.client.util.TerminalLog.log("UI/STATE",
                        "Session updated for " + owner.session.username);
                LoginPanel.clearFields();
                RegisterPanel.clearFields();
                LobbyPanel.updateSession(owner);
                owner.showPage("lobby");
                owner.send(ProtocolMessageType.LIST_ROOMS);
            }
            case ProtocolMessageType.LOGOUT_OK -> {
                owner.session.clear();
                LobbyPanel.updateSession(owner);
                owner.showPage("login");
            }
        }
    }
}
