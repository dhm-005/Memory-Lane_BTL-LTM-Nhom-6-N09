package com.cardgame.client.controller;

import com.cardgame.client.network.ProtocolMessageType;
import com.cardgame.client.view.MainFrame;
import com.cardgame.client.view.components.CardTile;
import com.cardgame.client.view.dialogs.SoloResultDialog;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static com.cardgame.client.view.UiTheme.*;

public final class SoloGameController {
    private final MainFrame view;

    public SoloGameController(MainFrame view) {
        this.view = view;
    }

    public void startSoloCampaign() {
        view.soloLevel = 1;
        view.soloPairsFound = 0;
        view.soloStartedAt = System.currentTimeMillis();
        view.soloFinished = false;
        view.soloAwaitingServer = false;
        stopSoloTimers();
        view.soloClock = new Timer(250, event -> updateSoloClock());
        view.soloClock.start();
        view.send(ProtocolMessageType.SOLO_START);
        view.send(ProtocolMessageType.SOLO_BEST);
        view.showPage("solo");
        setupSoloLevel();
    }

    public int pairsForLevel(int level) {
        return switch (level) {
            case 1 -> 2;
            case 2 -> 4;
            case 3 -> 8;
            case 4 -> 12;
            default -> 18;
        };
    }

    public int[] boardDimensionsForLevel(int level) {
        return switch (level) {
            case 1 -> new int[]{2, 2};
            case 2 -> new int[]{2, 4};
            case 3 -> new int[]{4, 4};
            case 4 -> new int[]{4, 6};
            default -> new int[]{6, 6};
        };
    }

    public void setupSoloLevel() {
        view.soloPairCount = pairsForLevel(view.soloLevel);
        view.soloPairsFound = 0;
        view.soloFirst = view.soloSecond = -1;
        view.soloBusy = false;
        view.soloMatched = new boolean[64];
        view.soloEverFlipped = new boolean[64];
        view.soloDeck = new int[64];
        List<Integer> values = new ArrayList<>();
        List<Integer> symbols = new ArrayList<>();
        for (int i = 0; i < SYMBOL_NAMES.length; i++) symbols.add(i);
        Collections.shuffle(symbols);
        for (int i = 0; i < view.soloPairCount; i++) {
            values.add(symbols.get(i));
            values.add(symbols.get(i));
        }
        Collections.shuffle(values);
        Arrays.fill(view.soloDeck, -1);
        for (int i = 0; i < values.size(); i++) view.soloDeck[i] = values.get(i);

        view.soloBoard.removeAll();
        int[] dimensions = boardDimensionsForLevel(view.soloLevel);
        int rows = dimensions[0], cols = dimensions[1];
        view.soloBoard.setLayout(new GridLayout(rows, cols, 7, 7));
        for (int i = 0; i < values.size(); i++) {
            final int index = i;
            CardTile tile = new CardTile();
            tile.setPreferredSize(new Dimension(70, 76));
            tile.setMinimumSize(new Dimension(46, 52));
            tile.addActionListener(event -> soloFlip(index));
            view.soloTiles[i] = tile;
            view.soloBoard.add(tile);
        }
        for (int i = values.size(); i < 64; i++) view.soloTiles[i] = null;
        view.soloLevelLabel.setText(
                "LEVEL " + view.soloLevel + " / 5 · " + rows + "×" + cols);
        view.soloPairsLabel.setText("0 / " + view.soloPairCount + " cặp");
        view.soloStatusLabel.setText(
                "Tìm đủ " + view.soloPairCount + " cặp để mở cấp tiếp theo.");
        view.soloBoard.revalidate();
        view.soloBoard.repaint();
        updateSoloClock();
    }

    public void soloFlip(int index) {
        if (view.soloFinished || view.soloBusy || view.soloMatched[index]
                || view.soloTiles[index] == null || index == view.soloFirst) return;
        CardTile tile = (CardTile) view.soloTiles[index];
        view.soloEverFlipped[index] = true;
        tile.setEverFlipped(true);
        tile.setSymbolIndex(view.soloDeck[index]);
        tile.setBackground(Color.WHITE);
        tile.repaint();
        if (view.soloFirst < 0) {
            view.soloFirst = index;
            return;
        }
        view.soloSecond = index;
        view.soloBusy = true;
        if (view.soloDeck[view.soloFirst] == view.soloDeck[view.soloSecond]) {
            view.soloMatched[view.soloFirst] = view.soloMatched[view.soloSecond] = true;
            view.soloPairsFound++;
            view.soloTiles[view.soloFirst].setBackground(MINT);
            view.soloTiles[view.soloSecond].setBackground(MINT);
            view.soloFirst = view.soloSecond = -1;
            view.soloBusy = false;
            view.soloPairsLabel.setText(
                    view.soloPairsFound + " / " + view.soloPairCount + " cặp");
            if (view.soloPairsFound == view.soloPairCount) finishSoloLevel();
        } else {
            view.soloResolveTimer = new Timer(850, event -> {
                CardTile first = (CardTile) view.soloTiles[view.soloFirst];
                CardTile second = (CardTile) view.soloTiles[view.soloSecond];
                first.setSymbolIndex(-1);
                second.setSymbolIndex(-1);
                first.setEverFlipped(view.soloEverFlipped[view.soloFirst]);
                second.setEverFlipped(view.soloEverFlipped[view.soloSecond]);
                first.setBackground(LAVENDER);
                second.setBackground(LAVENDER);
                first.repaint();
                second.repaint();
                view.soloFirst = view.soloSecond = -1;
                view.soloBusy = false;
            });
            view.soloResolveTimer.setRepeats(false);
            view.soloResolveTimer.start();
        }
    }

    public void finishSoloLevel() {
        if (view.soloAwaitingServer) return;
        view.soloAwaitingServer = true;
        view.soloPendingElapsed = System.currentTimeMillis() - view.soloStartedAt;
        if (view.soloRecordLabel != null) {
            view.soloRecordLabel.setText("Đang xác nhận kết quả với Server...");
        }
        view.soloStatusLabel.setText("Đang xác nhận kết quả level...");
        view.send(ProtocolMessageType.SOLO_LEVEL_COMPLETE, "level", view.soloLevel, "timeMs",
                (int) Math.min(Integer.MAX_VALUE, view.soloPendingElapsed));
    }

    public void acceptSoloLevel(int acceptedLevel) {
        if (!view.soloAwaitingServer || acceptedLevel != view.soloLevel) return;
        view.soloAwaitingServer = false;
        if (view.soloRecordLabel != null) {
            view.soloRecordLabel.setText("Thành tích tốt nhất hiện tại: Level "
                    + view.soloLevel + " · " + formatSoloTime(view.soloPendingElapsed));
        }
        if (view.soloLevel == 5) {
            view.soloFinished = true;
            stopSoloTimers();
            view.soloStatusLabel.setText("XUẤT SẮC! Hoàn thành cả 5 level trong "
                    + formatSoloTime(view.soloPendingElapsed) + ". Tổng thưởng: 40 xu.");
            SoloResultDialog.show(view.frame, formatSoloTime(view.soloPendingElapsed), 40);
            view.showPage("lobby");
            return;
        }
        int next = view.soloLevel + 1;
        view.soloStatusLabel.setText(view.soloLevel == 4
                ? "Hoàn thành Level 4! Bạn đã nhận mốc thưởng +20 xu."
                : "Hoàn thành Level " + view.soloLevel
                        + "! Chuẩn bị sang cấp tiếp theo...");
        Timer advance = new Timer(1000, event -> {
            view.soloLevel = next;
            setupSoloLevel();
        });
        advance.setRepeats(false);
        advance.start();
    }

    public void updateSoloClock() {
        if (view.soloTimerLabel != null && view.soloStartedAt > 0) {
            view.soloTimerLabel.setText(formatSoloTime(
                    System.currentTimeMillis() - view.soloStartedAt));
        }
    }

    public String formatSoloTime(long millis) {
        long sec = millis / 1000;
        return String.format("%02d:%02d", sec / 60, sec % 60);
    }

    public void stopSoloTimers() {
        if (view.soloClock != null) view.soloClock.stop();
        if (view.soloResolveTimer != null) view.soloResolveTimer.stop();
    }

    public void onServerError() {
        if (view.soloAwaitingServer) {
            view.soloAwaitingServer = false;
            setupSoloLevel();
        }
    }
}
