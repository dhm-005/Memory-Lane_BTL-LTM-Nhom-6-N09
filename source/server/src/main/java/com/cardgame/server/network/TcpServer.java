package com.cardgame.server.network;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.Semaphore;
import com.cardgame.server.util.TerminalLog;

public final class TcpServer {
    private static final int MAX_CLIENTS = 200;
    private final int port;
    private final Semaphore connections = new Semaphore(MAX_CLIENTS);

    public TcpServer(int port) {
        this.port = port;
    }

    public void start() throws IOException {
        try (ServerSocket server = new ServerSocket(port)) {
            TerminalLog.log("NET", "Server listening on port=" + port);
            while (true) {
                Socket socket = server.accept();
                TerminalLog.log("NET", "Client connected: " + socket.getRemoteSocketAddress());
                if (!connections.tryAcquire()) {
                    TerminalLog.log("NET", "Connection limit reached; rejected "
                            + socket.getRemoteSocketAddress());
                    socket.close();
                    continue;
                }
                try {
                    new ClientHandler(socket, connections::release).start();
                } catch (RuntimeException e) {
                    connections.release();
                    socket.close();
                    System.err.println("[TCP] Cannot start client handler: " + e.getMessage());
                }
            }
        }
    }
}
