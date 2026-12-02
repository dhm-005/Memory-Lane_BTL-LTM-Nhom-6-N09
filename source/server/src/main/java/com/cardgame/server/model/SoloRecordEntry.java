package com.cardgame.server.model;

public record SoloRecordEntry(
        String username,
        int bestLevel,
        Long bestTimeMillis) {
}
