package com.cardgame.server.model;

public record MatchHistoryEntry(
        String roomId,
        String opponentUsername,
        int playerScore,
        int opponentScore,
        String status,
        int coinChange,
        String endedAt) {
}
