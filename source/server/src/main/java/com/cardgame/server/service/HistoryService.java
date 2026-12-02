package com.cardgame.server.service;


import com.cardgame.server.network.ProtocolMessageType;
import tools.jackson.databind.node.ObjectNode;
import tools.jackson.databind.node.ArrayNode;
import com.cardgame.server.network.ClientHandler;
import com.cardgame.server.repository.GameRepository;
import com.cardgame.server.model.LeaderboardEntry;
import com.cardgame.server.model.MatchHistoryEntry;
import com.cardgame.server.util.Json;
import java.util.List;
import static com.cardgame.server.MainServer.error;
public final class HistoryService {
    private HistoryService() {
    }
    public static void history(ClientHandler client) {
        if (client.userId <= 0) { client.send(error("Vui lòng đăng nhập trước.")); return; }
        try {
            ObjectNode response = Json.object(ProtocolMessageType.HISTORY);
            ArrayNode items = Json.MAPPER.createArrayNode();
            for (MatchHistoryEntry entry : GameRepository.findHistory(client.userId)) {
                ObjectNode item = Json.MAPPER.createObjectNode();
                item.put("room", entry.roomId());
                item.put("opponent", entry.opponentUsername());
                item.put("score", entry.playerScore() + " - " + entry.opponentScore());
                item.put("result", historyResult(entry));
                item.put("coinChange", entry.coinChange());
                item.put("ended", entry.endedAt());
                items.add(item);
            }
            response.set("items", items);
            client.send(response);
        } catch (Exception e) {
            client.send(error("Không tải được lịch sử: " + e.getMessage()));
        }
    }
    public static void leaderboard(ClientHandler client) {
        if (client.userId <= 0) { client.send(error("Vui lòng đăng nhập trước.")); return; }
        try {
            ObjectNode response = Json.object(ProtocolMessageType.LEADERBOARD);
            ArrayNode items = Json.MAPPER.createArrayNode();
            List<LeaderboardEntry> entries = GameRepository.findLeaderboard();
            for (LeaderboardEntry entry : entries) {
                ObjectNode item = Json.MAPPER.createObjectNode();
                item.put("username", entry.username());
                item.put("points", entry.points());
                item.put("wins", entry.wins());
                item.put("winRate", entry.completedGames() == 0
                        ? 0 : entry.wins() * 100.0 / entry.completedGames());
                items.add(item);
            }
            response.set("items", items);
            client.send(response);
        } catch (Exception e) {
            client.send(error("Không tải được bảng xếp hạng: " + e.getMessage()));
        }
    }

    private static String historyResult(MatchHistoryEntry entry) {
        if ("CANCELLED".equals(entry.status())) return "Đã hủy";
        if (entry.playerScore() == entry.opponentScore()) return "Hòa";
        return entry.playerScore() > entry.opponentScore() ? "Thắng" : "Thua";
    }
}
