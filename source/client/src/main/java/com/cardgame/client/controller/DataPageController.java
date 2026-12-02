package com.cardgame.client.controller;

import com.cardgame.client.network.ProtocolMessageType;
import com.cardgame.client.util.Json;
import com.cardgame.client.view.MainFrame;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.util.Locale;

import static com.cardgame.client.view.UiTheme.*;

public final class DataPageController {
    private final MainFrame view;

    public DataPageController(MainFrame view) {
        this.view = view;
    }

    public void requestHistory() {
        view.send(ProtocolMessageType.HISTORY);
    }

    public void requestLeaderboard(boolean solo) {
        view.send(solo ? ProtocolMessageType.SOLO_LEADERBOARD : ProtocolMessageType.LEADERBOARD);
    }

    public void requestCollection() {
        view.send(ProtocolMessageType.CARD_COLLECTION);
    }

    public void updateLeaderboardTabs() {
        if (view.soloLeaderboardTab == null || view.pvpLeaderboardTab == null) return;
        view.soloLeaderboardTab.setBackground(
                view.showingSoloLeaderboard ? PURPLE_DARK : LAVENDER);
        view.soloLeaderboardTab.setForeground(
                view.showingSoloLeaderboard ? java.awt.Color.WHITE : PURPLE_DARK);
        view.pvpLeaderboardTab.setBackground(
                !view.showingSoloLeaderboard ? PURPLE_DARK : LAVENDER);
        view.pvpLeaderboardTab.setForeground(
                !view.showingSoloLeaderboard ? java.awt.Color.WHITE : PURPLE_DARK);
    }

    public void updateDataPage(String pageName, ArrayNode rows, String[] keys) {
        JTable table;
        String[] labels;
        if (pageName.equals("history")) {
            table = view.historyTable;
            labels = new String[]{"Đối thủ", "Tỉ số", "Kết quả", "Xu thay đổi", "Thời gian"};
        } else {
            table = view.leaderboardTable;
            labels = pageName.equals("soloLeaderboard")
                    ? new String[]{"Người chơi", "Level cao nhất", "Thành tích", "Thời gian tốt nhất"}
                    : new String[]{"Người chơi", "Điểm", "Số trận thắng", "Tỷ lệ thắng (%)"};
        }
        if (table == null) return;

        DefaultTableModel model = new DefaultTableModel(labels, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        if (rows != null) {
            for (JsonNode element : rows) {
                ObjectNode obj = (ObjectNode) element;
                Object[] row = new Object[keys.length];
                for (int i = 0; i < keys.length; i++) {
                    row[i] = obj.has(keys[i]) && !obj.get(keys[i]).isNull()
                            ? (keys[i].equals("winRate")
                                    ? String.format(Locale.US, "%.2f",
                                            obj.get(keys[i]).asDouble())
                                    : obj.get(keys[i]).asText())
                            : "";
                }
                if (pageName.equals("history") && row.length > 3 && row[3] != null) {
                    try {
                        int coins = Integer.parseInt(row[3].toString());
                        if (coins > 0) row[3] = "+" + coins;
                    } catch (NumberFormatException ignored) {
                    }
                }
                model.addRow(row);
            }
        }
        table.setModel(model);
        view.styleTable(table);
        if (pageName.equals("leaderboard")) {
            view.decorateLeaderboard(table);
            view.showingSoloLeaderboard = false;
            updateLeaderboardTabs();
        } else if (pageName.equals("soloLeaderboard")) {
            view.decorateLeaderboard(table);
            view.showingSoloLeaderboard = true;
            updateLeaderboardTabs();
        } else {
            view.decorateHistory(table);
        }
        view.showPage(pageName.equals("history") ? "history" : "leaderboard");
    }

    public void updateCollection(ArrayNode rows) {
        if (view.collectionTable == null) return;
        DefaultTableModel model = new DefaultTableModel(new String[]{
                "Mã thẻ", "Nhóm", "Tên thẻ", "Mô tả", "Giá (xu)"
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        if (rows != null) {
            for (JsonNode element : rows) {
                ObjectNode card = (ObjectNode) element;
                String category = Json.str(card, "category");
                category = category.equals("ATTACK") ? "Tấn công"
                        : category.equals("SUPPORT") ? "Hỗ trợ" : "May mắn";
                model.addRow(new Object[]{
                        Json.str(card, "code"), category, Json.str(card, "name"),
                        Json.str(card, "description"), Json.integer(card, "price", 0)
                });
            }
        }
        view.collectionTable.setModel(model);
        view.styleTable(view.collectionTable);
        view.collectionTable.setRowHeight(58);
        if (view.collectionTable.getColumnCount() > 3) {
            view.collectionTable.getColumnModel().getColumn(3).setPreferredWidth(520);
        }
        view.showPage("collection");
    }
}
