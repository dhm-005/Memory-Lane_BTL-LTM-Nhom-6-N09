package com.cardgame.client.util;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public final class TerminalLog {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private TerminalLog() {
    }

    public static synchronized void log(String category, String message) {
        String singleLine = message.replace("\r", "\\r").replace("\n", "\\n");
        System.out.printf("[%s] [%s] %s%n", LocalTime.now().format(TIME), category, singleLine);
    }
}
