package com.cardgame.server.network;


import tools.jackson.databind.node.ObjectNode;
import com.cardgame.server.MainServer;
import com.cardgame.server.model.Room;
import com.cardgame.server.model.User;
import com.cardgame.server.util.Json;
import com.cardgame.server.util.TerminalLog;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
public final class ClientHandler extends Thread {
    public final Socket socket;
    private BufferedReader reader;
    private BufferedWriter writer;
    private final Runnable onClose;
    public volatile int userId = -1;
    public volatile String username = "";
    public volatile Room room;
    public int soloProgressLevel;
    public long soloRunStartedAtNanos;
    public long soloLevelStartedAtNanos;
    public ClientHandler(Socket socket) {
        this(socket, () -> {});
    }
    public ClientHandler(Socket socket, Runnable onClose) {
        this.socket = socket;
        this.onClose = onClose;
        setName("client-" + socket.getPort());
    }

    public synchronized void setUser(User user) {
        if (user == null) {
            userId = -1;
            username = "";
            soloProgressLevel = 0;
            soloRunStartedAtNanos = 0;
            soloLevelStartedAtNanos = 0;
        } else {
            userId = user.getId();
            username = user.getUsername();
        }
    }

    private String peer() {
        String identity = username == null || username.isBlank() ? remoteAddress() : username;
        return identity + "/" + remoteAddress();
    }

    private String remoteAddress() {
        return String.valueOf(socket.getRemoteSocketAddress());
    }

    public synchronized void send(ObjectNode message) {
        try {
            if (writer != null) {
                String type = Json.str(message, "type");
                TerminalLog.log("SEND", "[" + peer() + "] -> type=" + type);
                Json.send(writer, message);
            }
        } catch (IOException e) {
            TerminalLog.log("NET", "Send failed to [" + peer() + "]: " + e.getMessage());
            try {
                socket.close();
            } catch (IOException ignored) {
            }
        }
    }
    @Override
    public void run() {
        try {
            socket.setKeepAlive(true);
            reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
            String line;
            while ((line = readBoundedLine(reader, 65536)) != null) {
                try {
                    ObjectNode message = Json.parse(line);
                    logReceived(message);
                    MessageDispatcher.dispatch(this, message);
                } catch (Exception e) {
                    TerminalLog.log("NET", "Invalid request from [" + peer() + "]: "
                            + e.getClass().getSimpleName());
                    send(MainServer.error("Yêu cầu không hợp lệ: " + e.getMessage()));
                }
            }
        } catch (IOException e) {
            TerminalLog.log("NET", "Connection error for [" + peer() + "]: " + e.getMessage());
        } finally {
            try {
                disconnect();
            } finally {
                onClose.run();
            }
        }

    }

    private void logReceived(ObjectNode message) {
        ObjectNode safeMessage = message.deepCopy();
        String type = Json.str(message, "type");
        if (ProtocolMessageType.LOGIN.equals(type)
                || ProtocolMessageType.REGISTER.equals(type)
                || ProtocolMessageType.CHANGE_PASSWORD.equals(type)) {
            for (String field : new String[]{"password", "oldPassword", "newPassword"}) {
                if (safeMessage.has(field)) safeMessage.put(field, "[REDACTED]");
            }
        }
        TerminalLog.log("RECV", "[" + peer() + "] -> type=" + type
                + " payload=" + safeMessage);
    }
    private String readBoundedLine(BufferedReader input, int maxLength) throws IOException {
        StringBuilder line = new StringBuilder();
        int value;
        while ((value = input.read()) != -1) {
            if (value == '\n') return line.toString();
            if (value != '\r') {
                if (line.length() >= maxLength) throw new IOException("Dữ liệu gửi lên vượt quá giới hạn.");
                line.append((char) value);
            }
        }
        return line.isEmpty() ? null : line.toString();
    }
    public void disconnect() {
        String disconnectedUser = username;
        String endpoint = remoteAddress();
        if (userId > 0) OnlineUsers.all().remove(userId, this);
        Room currentRoom = room;
        try {
            if (currentRoom != null) currentRoom.playerDisconnected(this);
        } finally {
            setUser(null);
            try {
                socket.close();
            } catch (IOException ignored) {
            }
            TerminalLog.log("NET", "Client disconnected: "
                    + (disconnectedUser == null || disconnectedUser.isBlank()
                    ? endpoint : disconnectedUser + "/" + endpoint));
        }
    }
}
