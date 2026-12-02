package com.cardgame.client.controller;

import com.cardgame.client.network.NetworkClient;
import com.cardgame.client.view.MainFrame;
import com.cardgame.client.util.TerminalLog;
import javax.swing.SwingUtilities;
import java.io.IOException;

public final class ClientConnectionController {
    private final MainFrame view;

    public ClientConnectionController(MainFrame view) {
        this.view = view;
    }

    public void connect() {
        if (view.networkClient != null) {
            view.networkClient.close();
        }

        String host = System.getProperty("cardgame.host",
                System.getenv().getOrDefault("CARDGAME_HOST", "10.199.133.152"));
        int port = Integer.getInteger("cardgame.port",
                Integer.parseInt(System.getenv().getOrDefault("CARDGAME_PORT", "5000")));

        view.networkClient = new NetworkClient(host, port,
                message -> SwingUtilities.invokeLater(() -> view.handle(message)),
                error -> SwingUtilities.invokeLater(() -> handleConnectionError(error)));
        view.networkClient.connect();

        if (view.reconnectTimer == null) {
            view.reconnectTimer = new javax.swing.Timer(3000, event -> {
                if (view.networkClient != null && !view.networkClient.isConnected()
                        && !view.networkClient.isConnecting()) {
                    TerminalLog.log("NET", "Automatic reconnect to " + host + ":" + port);
                    view.networkClient.connect();
                }
            });
            view.reconnectTimer.start();
        }
    }

    private void handleConnectionError(String error) {
        if (view.loginButton != null) view.loginButton.setEnabled(true);
        if (view.registerButton != null) view.registerButton.setEnabled(true);
        view.session.clear();
        view.stopPvpTurnClock();
        view.stopSoloTimers();
        view.showPage("login");
        view.popup(error);
    }

    public void handleSessionReplaced(String message) {
        view.session.clear();
        view.stopPvpTurnClock();
        com.cardgame.client.view.dialogs.RpsDialog.closeActive();
        com.cardgame.client.view.dialogs.OrderChoiceDialog.closeActive();
        com.cardgame.client.view.dialogs.CardPurchaseDialog.closeActive();
        com.cardgame.client.view.dialogs.CardUseDialog.closeActive();
        if (view.loginButton != null) view.loginButton.setEnabled(true);
        if (view.registerButton != null) view.registerButton.setEnabled(true);
        com.cardgame.client.view.LoginPanel.clearFields();
        com.cardgame.client.view.RegisterPanel.clearFields();
        view.showPage("login");
        view.popup(message == null || message.isBlank()
                ? "Tài khoản đã được đăng nhập trên thiết bị khác. Vui lòng đăng nhập lại."
                : message + " Vui lòng đăng nhập lại.");
        connect();
    }

    public void send(String type, Object... pairs) {
        if (view.networkClient == null || !view.networkClient.isConnected()) {
            view.popup("Chưa kết nối Server.");
            if (view.loginButton != null) view.loginButton.setEnabled(true);
            if (view.registerButton != null) view.registerButton.setEnabled(true);
            return;
        }
        try {
            view.networkClient.send(type, pairs);
        } catch (IOException e) {
            if (view.loginButton != null) view.loginButton.setEnabled(true);
            if (view.registerButton != null) view.registerButton.setEnabled(true);
            view.popup("Không gửi được yêu cầu: " + e.getMessage());
        }
    }
}
