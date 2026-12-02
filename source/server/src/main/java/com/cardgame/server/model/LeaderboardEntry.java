package com.cardgame.server.model;

public record LeaderboardEntry(
        String username,
        int points,
        int wins,
        int completedGames) {
}
