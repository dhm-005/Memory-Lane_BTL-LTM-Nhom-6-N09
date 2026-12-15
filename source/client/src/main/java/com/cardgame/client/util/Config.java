package com.cardgame.client.util;

import java.io.InputStream;
import java.util.Properties;

public final class Config {
    private static final String serverHost;
    private static final int serverPort;

    static {
        Properties properties = new Properties();
        try (InputStream input = Config.class.getClassLoader().getResourceAsStream("config.properties")) {
            if (input != null) {
                properties.load(input);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        String defaultHost = properties.getProperty("CARDGAME_HOST", "127.0.0.1").trim();
        String defaultPort = properties.getProperty("CARDGAME_PORT", "5000").trim();

        serverHost = System.getProperty("cardgame.host",
                System.getenv().getOrDefault("CARDGAME_HOST", defaultHost));
        serverPort = Integer.getInteger("cardgame.port",
                Integer.parseInt(System.getenv().getOrDefault("CARDGAME_PORT", defaultPort)));
    }

    private Config() {}

    public static String getServerHost() {
        return serverHost;
    }

    public static int getServerPort() {
        return serverPort;
    }
}
