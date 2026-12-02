package com.cardgame.client.controller;

import com.cardgame.client.network.ProtocolMessageType;
import com.cardgame.client.view.MainFrame;
import com.cardgame.client.view.dialogs.CardPurchaseDialog;
import com.cardgame.client.view.dialogs.CardUseDialog;
import com.cardgame.client.view.dialogs.OrderChoiceDialog;
import com.cardgame.client.view.dialogs.RpsDialog;
import javax.swing.Timer;
import java.awt.Color;

import static com.cardgame.client.view.UiTheme.PURPLE_DARK;

public final class PvpGameController {
    private final MainFrame view;

    public PvpGameController(MainFrame view) {
        this.view = view;
    }

    public void startTurnClock(int seconds) {
        if (view.pvpTurnClock != null) view.pvpTurnClock.stop();
        int duration = Math.max(1, seconds);
        view.pvpTurnDeadline = System.currentTimeMillis() + duration * 1000L;
        updateTurnClock();
        view.pvpTurnClock = new Timer(200, event -> updateTurnClock());
        view.pvpTurnClock.start();
    }

    public void updateTurnClock() {
        if (view.turnTimerLabel == null || view.pvpTurnDeadline <= 0) return;
        long remaining = Math.max(0,
                (view.pvpTurnDeadline - System.currentTimeMillis() + 999) / 1000);
        view.turnTimerLabel.setText("Thời gian lượt: " + remaining + "s");
        view.turnTimerLabel.setForeground(remaining <= 10
                ? new Color(200, 45, 55) : PURPLE_DARK);
        if (remaining == 0 && view.pvpTurnClock != null) view.pvpTurnClock.stop();
    }

    public void stopTurnClock() {
        if (view.pvpTurnClock != null) view.pvpTurnClock.stop();
        view.pvpTurnDeadline = 0;
        if (view.turnTimerLabel != null) view.turnTimerLabel.setText("Thời gian lượt: —");
    }

    public void showCardPurchaseDialog(tools.jackson.databind.node.ArrayNode cards) {
        CardPurchaseDialog.show(view.frame, view.session.coins, cards,
                selected -> view.send(ProtocolMessageType.BUY_SELECTION, "codes", selected),
                selected -> {
                    view.send(ProtocolMessageType.BUY_SELECTION, "codes", selected);
                    view.send(ProtocolMessageType.BUY_CONFIRM);
                });
    }

    public void useOwnedCard(String code) {
        if (!view.availableCardCodes.contains(code)) return;
        if (code.equals("A02") || code.equals("S01")) {
            if (!CardUseDialog.confirmTargetCard(view.frame, code)) return;
            view.selectingCardTarget = true;
            view.pendingCardUseCode = code;
            view.availableCardCodes.clear();
            view.renderPrivateCards();
            view.setTurnIndicator(true);
            view.refreshBoardEnabled();
            return;
        }
        if (CardUseDialog.confirmUse(view.frame,
                view.privateCardNames.getOrDefault(code, code))) {
            view.availableCardCodes.clear();
            view.myTurn = false;
            view.renderPrivateCards();
            view.refreshBoardEnabled();
            view.send(ProtocolMessageType.USE_CARD, "code", code, "index", -1);
        }
    }

    public void showOrderChoiceDialog() {
        OrderChoiceDialog.show(view.frame,
                order -> view.send(ProtocolMessageType.CHOOSE_ORDER, "order", order));
    }

    public void showRpsChoiceDialog(boolean tie) {
        RpsDialog.show(view.frame, tie,
                choice -> view.send(ProtocolMessageType.RPS_CHOICE, "choice", choice));
    }
}
