package com.cardgame.client.controller;

import com.cardgame.client.network.ProtocolMessageType;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;
import com.cardgame.client.util.Json;
import com.cardgame.client.model.RoomInfo;
import com.cardgame.client.view.MainFrame;
import com.cardgame.client.view.components.CardTile;
import com.cardgame.client.view.dialogs.*;
import javax.swing.*;
import java.awt.*;
import java.util.Arrays;
import static com.cardgame.client.view.MainFrame.*;
import static com.cardgame.client.view.UiTheme.*;

public final class GameResponseHandler {
    private GameResponseHandler() {}

    public static void handle(MainFrame owner, ObjectNode m) {
        String type = Json.str(m, "type");
        switch (type) {
            case ProtocolMessageType.SOLO_BEST -> {
                int bestLevel=Json.integer(m,"level",0);
                long bestTime=m.has("timeMs")&&!m.get("timeMs").isNull()?m.get("timeMs").asLong():-1;
                if (owner.soloRecordLabel != null) owner.soloRecordLabel.setText(bestLevel <= 0 ? "Thành tích tốt nhất: chưa có" : (bestTime >= 0 ? "Thành tích tốt nhất: Level " + bestLevel + " · " + owner.formatSoloTime(bestTime) : "Thành tích tốt nhất: đã hoàn thành đến Level " + bestLevel));
            }
            case ProtocolMessageType.SOLO_LEVEL_OK -> owner.acceptSoloLevel(Json.integer(m,"level",0));
            case ProtocolMessageType.SOLO_REWARD_OK -> {
                owner.session.coins = Json.integer(m,"coins",owner.session.coins);
                if (owner.coinLabel != null) owner.coinLabel.setText("Xu: " + owner.session.coins);
                owner.soloStatusLabel.setText(owner.soloStatusLabel.getText() + "  (+20 xu đã cộng)");
            }
            case ProtocolMessageType.RPS_START -> owner.showRpsChoiceDialog(false);
            case ProtocolMessageType.RPS_WAIT -> owner.gameStatus.setText("Đang chờ đối thủ chọn oẳn tù tì...");
            case ProtocolMessageType.RPS_TIE -> owner.showRpsChoiceDialog(true);
            case ProtocolMessageType.RPS_RESULT -> {
                if(m.has("youWin")&&m.get("youWin").asBoolean()) owner.showOrderChoiceDialog();
                else owner.gameStatus.setText("Đối thủ thắng oẳn tù tì và đang chọn thứ tự đánh trước/sau.");
            }
            case ProtocolMessageType.ORDER_SELECTED -> {
                /* Thứ tự đã chọn; không giữ dòng đánh trước/đánh sau trong màn chơi. */
            }
            case ProtocolMessageType.CARD_OFFERS -> {
                if (m.get("cards") instanceof ArrayNode cards) owner.showCardPurchaseDialog(cards);
            }
            case ProtocolMessageType.BUY_CONFIRMED, ProtocolMessageType.COINS_UPDATED -> {
                owner.session.coins=Json.integer(m,"coins",owner.session.coins);
                if(owner.coinLabel!=null)owner.coinLabel.setText("Xu: "+owner.session.coins);
            }
            case ProtocolMessageType.GAME_START -> {
                Arrays.fill(owner.revealed,false);
                Arrays.fill(owner.matched,false);
                Arrays.fill(owner.locked,false);
                Arrays.fill(owner.privatePeek,false);
                owner.ownedCardCodes.clear();
                owner.availableCardCodes.clear();
                owner.usedCardCodes.clear();
                owner.cardPromptPhase="";
                owner.selectingCardTarget=false;
                owner.pendingCardUseCode="";
                for(int i=0;i<PVP_BOARD_SIZE;i++){
                    CardTile tile=(CardTile)owner.cardButtons[i];
                    tile.setSymbolIndex(-1);
                    tile.setBackground(LAVENDER);
                    tile.setEnabled(true);
                    tile.repaint();
                }
                String p1=Json.str(m,"player1"),p2=Json.str(m,"player2");
                String me=owner.session.username.equals(p1)?p1:p2;
                String opponent=owner.session.username.equals(p1)?p2:p1;
                if(owner.playerNamesLabel!=null)owner.playerNamesLabel.setText("Bạn: "+me+"     |     Đối thủ: "+opponent);
                owner.myTurn=owner.session.username.equals(Json.str(m,"currentPlayer"));
                owner.scoreLabel.setText("0   —   0");
                owner.setTurnIndicator(owner.myTurn);
                owner.showPage("game");
                owner.stopPvpTurnClock();
                owner.matchLogArea.setText("");
                owner.appendLog("Trận đấu bắt đầu. Bàn chơi có 18 cặp.");
                owner.refreshBoardEnabled();
            }
            case ProtocolMessageType.PRIVATE_CARDS -> {
                if (m.get("cards") instanceof ArrayNode cards) owner.refreshPrivateCards(cards);
            }
            case ProtocolMessageType.CARD_FLIP -> {
                int i=Json.integer(m,"index",-1),v=Json.integer(m,"value",-1);
                if(i>=0&&i<PVP_BOARD_SIZE){
                    owner.revealed[i]=true;
                    owner.privatePeek[i]=false;
                    ((CardTile)owner.cardButtons[i]).setSymbolIndex(v);
                    owner.cardButtons[i].setBackground(YELLOW);
                    owner.cardButtons[i].setEnabled(false);
                    owner.cardButtons[i].repaint();
                }
                String by=Json.str(m,"by");
                if(!by.isBlank()) {
                    if(by.equals("Ngôi sao may mắn")) owner.appendLog(by+" đã lật một lá bài.", new Color(200, 45, 55));
                    else owner.appendLog(by+" đã lật một lá bài.");
                }
                if(owner.session.username.equals(by)&&owner.cardPromptPhase.equals("TURN")){
                    owner.availableCardCodes.clear();
                    owner.cardPromptPhase="";
                    owner.renderPrivateCards();
                }
                int count=0;
                for(int j=0;j<PVP_BOARD_SIZE;j++)if(owner.revealed[j]&&!owner.privatePeek[j])count++;
                if(count>=2)for(int j=0;j<PVP_BOARD_SIZE;j++)owner.cardButtons[j].setEnabled(false);
            }
            case ProtocolMessageType.ROUND_RESULT -> {
                int s1=Json.integer(m,"score1",0),s2=Json.integer(m,"score2",0);
                owner.scoreLabel.setText(owner.scoreForMe(s1,s2,m));
                boolean match=m.has("matched")&&m.get("matched").asBoolean();
                int a=Json.integer(m,"indexA",-1),b=Json.integer(m,"indexB",-1);
                if(match){
                    if(a>=0&&a<PVP_BOARD_SIZE){
                        owner.matched[a]=true;
                        owner.revealed[a]=false;
                        owner.cardButtons[a].setBackground(MINT);
                    }
                    if(b>=0&&b<PVP_BOARD_SIZE){
                        owner.matched[b]=true;
                        owner.revealed[b]=false;
                        owner.cardButtons[b].setBackground(MINT);
                    }
                    owner.appendLog(Json.str(m,"player")+" đã ghép đúng một cặp!");
                    owner.refreshBoardEnabled();
                } else owner.appendLog(Json.str(m,"player")+" lật sai. Hai lá sẽ úp lại sau 1,5 giây.");
                owner.myTurn=owner.session.username.equals(Json.str(m,"currentPlayer"));
                owner.setTurnIndicator(owner.myTurn);
            }
            case ProtocolMessageType.BOARD_RESET -> {
                for(int i=0;i<PVP_BOARD_SIZE;i++)if(!owner.matched[i]){
                    owner.revealed[i]=false;
                    owner.privatePeek[i]=false;
                    ((CardTile)owner.cardButtons[i]).setSymbolIndex(-1);
                    owner.cardButtons[i].setBackground(owner.locked[i]?PINK:LAVENDER);
                }
                owner.refreshBoardEnabled();
            }
            case ProtocolMessageType.TURN_CHANGED -> {
                owner.startPvpTurnClock(Json.integer(m,"turnSeconds",60));
                owner.myTurn=owner.session.username.equals(Json.str(m,"currentPlayer"));
                boolean keepStartOptions=owner.myTurn&&owner.cardPromptPhase.equals("TURN")&&!owner.availableCardCodes.isEmpty();
                if(!keepStartOptions){
                    owner.availableCardCodes.clear();
                    owner.cardPromptPhase="";
                }
                owner.selectingCardTarget=false;
                owner.pendingCardUseCode="";
                owner.renderPrivateCards();
                owner.scoreLabel.setText(owner.scoreForMe(Json.integer(m,"score1",0),Json.integer(m,"score2",0),m));
                Arrays.fill(owner.locked,false);
                int li=Json.integer(m,"lockedIndex",-1);
                if(li>=0&&li<PVP_BOARD_SIZE)owner.locked[li]=true;
                for(int i=0;i<PVP_BOARD_SIZE;i++)if(!owner.matched[i]&&!owner.revealed[i])owner.cardButtons[i].setBackground(owner.locked[i]?PINK:LAVENDER);
                owner.setTurnIndicator(owner.myTurn);
                owner.refreshBoardEnabled();
            }
            case ProtocolMessageType.CARD_PROMPT -> {
                owner.availableCardCodes.clear();
                ArrayNode eligible = m.get("eligible") instanceof ArrayNode array ? array : null;
                if(eligible!=null)for(JsonNode e:eligible)owner.availableCardCodes.add(e.asText());
                owner.cardPromptPhase=Json.str(m,"phase");
                owner.myTurn=true;
                owner.renderPrivateCards();
                owner.refreshBoardEnabled();
                owner.setTurnIndicator(true);
            }
            case ProtocolMessageType.CARD_USED -> {
                String player=Json.str(m,"player"),code=Json.str(m,"code");
                owner.appendLog(player+" đã sử dụng thẻ "+Json.str(m,"name")+".", new Color(200, 45, 55));
                if(player.equals(owner.session.username)){
                    owner.usedCardCodes.add(code);
                    owner.availableCardCodes.remove(code);
                    owner.renderPrivateCards();
                }
            }
            case ProtocolMessageType.CARD_EFFECT -> owner.appendLog(Json.str(m,"message"), new Color(200, 45, 55));
            case ProtocolMessageType.SHIELD_PROMPT -> owner.send(ProtocolMessageType.SHIELD_RESPONSE, "use", CardUseDialog.confirmShield(owner.frame, Json.str(m, "code")));
            case ProtocolMessageType.SHIELD_BLOCKED -> owner.appendLog(Json.str(m,"player")+" đã dùng Khiên bảo vệ và chặn đòn tấn công.", new Color(200, 45, 55));
            case ProtocolMessageType.PRIVATE_REVEAL -> {
                int i=Json.integer(m,"index",-1),v=Json.integer(m,"value",-1);
                if(i>=0&&i<PVP_BOARD_SIZE){
                    owner.revealed[i]=true;
                    owner.privatePeek[i]=true;
                    ((CardTile)owner.cardButtons[i]).setSymbolIndex(v);
                    owner.cardButtons[i].setBackground(new Color(220,245,232));
                    javax.swing.Timer hideTimer=new javax.swing.Timer(2000,e->{
                        owner.revealed[i]=false;owner.privatePeek[i]=false;((CardTile)owner.cardButtons[i]).setSymbolIndex(-1);owner.cardButtons[i].setBackground(owner.locked[i]?PINK:LAVENDER);owner.refreshBoardEnabled();
                    }
                    );
                    hideTimer.setRepeats(false);
                    hideTimer.start();
                }
            }
            case ProtocolMessageType.CARD_FAILED -> owner.appendLog("Ngôi sao may mắn không thành công.", new Color(200, 45, 55));
            case ProtocolMessageType.BONUS_ATTEMPT -> owner.appendLog("Tăng tốc: người chơi được thêm một lần thử.", new Color(200, 45, 55));
            case ProtocolMessageType.LUCKY_PAIR -> {
                int a=Json.integer(m,"indexA",-1),b=Json.integer(m,"indexB",-1);
                for(int i:new int[]{
                    a,b
                }
                )if(i>=0&&i<PVP_BOARD_SIZE){
                    owner.matched[i]=true;
                    owner.revealed[i]=false;
                    owner.cardButtons[i].setBackground(MINT);
                    owner.cardButtons[i].repaint();
                }
                owner.appendLog(Json.str(m,"player")+" đã được Ngôi sao may mắn ghép một cặp!", new Color(200, 45, 55));
                owner.refreshBoardEnabled();
            }
            case ProtocolMessageType.BOARD_SHUFFLED -> owner.appendLog("Ảo ảnh đã đổi vị trí hai lá bài.", new Color(200, 45, 55));
            case ProtocolMessageType.TURN_SKIPPED -> owner.appendLog(Json.str(m,"player")+" bị mất lượt.", new Color(200, 45, 55));
            case ProtocolMessageType.TURN_TIMEOUT -> owner.appendLog(Json.str(m,"player")+" hết 60 giây, lượt được tự động chuyển.");
            case ProtocolMessageType.GAME_OVER -> {
                owner.stopPvpTurnClock();
                int s1=Json.integer(m,"score1",0),s2=Json.integer(m,"score2",0);
                String winner=Json.str(m,"winner");
                int myCoin=owner.session.username.equals(Json.str(m,"player1"))?Json.integer(m,"coin1",0):Json.integer(m,"coin2",0);
                int myRank=owner.session.username.equals(Json.str(m,"player1"))?Json.integer(m,"rank1",0):Json.integer(m,"rank2",0);
                int purchaseCoin=owner.session.username.equals(Json.str(m,"player1"))?Json.integer(m,"purchaseCoin1",0):Json.integer(m,"purchaseCoin2",0);
                int finishCoin=owner.session.username.equals(Json.str(m,"player1"))?Json.integer(m,"finishCoin1",myCoin):Json.integer(m,"finishCoin2",myCoin);
                int exactCoins=owner.session.username.equals(Json.str(m,"player1"))?Json.integer(m,"coins1",-1):Json.integer(m,"coins2",-1);
                owner.session.coins=exactCoins>=0?exactCoins:Math.max(0,owner.session.coins+myCoin);
                owner.session.rankingPoints+=myRank;
                if(owner.coinLabel!=null)owner.coinLabel.setText("Xu: "+owner.session.coins);
                String result=winner.equals("DRAW")?"Hai người hòa nhau!":winner.equals(owner.session.username)?"Chúc mừng! Bạn đã chiến thắng!":"Bạn đã thua. Chơi lại nhé!";
                int myS=owner.session.username.equals(Json.str(m,"player1"))?s1:s2, oppS=owner.session.username.equals(Json.str(m,"player1"))?s2:s1;
                MatchResultDialog.show(owner.frame, result, myS, oppS, purchaseCoin, finishCoin, myRank);
                owner.session.roomId="";
                owner.showPage("lobby");
                owner.send(ProtocolMessageType.LIST_ROOMS);
            }
            case ProtocolMessageType.MATCH_CANCELLED -> {
                CardUseDialog.closeActive();
                owner.stopPvpTurnClock();
                int myCoin=owner.session.username.equals(Json.str(m,"player1"))?Json.integer(m,"coin1",0):Json.integer(m,"coin2",0);
                int exactCoins=owner.session.username.equals(Json.str(m,"player1"))?Json.integer(m,"coins1",-1):Json.integer(m,"coins2",-1);
                owner.session.coins=exactCoins>=0?exactCoins:Math.max(0,owner.session.coins+myCoin);
                if(owner.coinLabel!=null)owner.coinLabel.setText("Xu: "+owner.session.coins);
                boolean isPlayer1 = owner.session.username.equals(Json.str(m, "player1"));
                boolean isQuitter = owner.session.username.equals(Json.str(m, "quitter"));

                int purchaseCoin = isQuitter
                        ? (isPlayer1
                            ? Json.integer(m, "purchaseCoin1", 0)
                            : Json.integer(m, "purchaseCoin2", 0))
                        : 0;

                // Trận bị hủy nên không có xu hoàn thành
                int finishCoin = isQuitter ? -10 : 0;


                MatchCancelledDialog.show(owner.frame, Json.str(m,"reason"), purchaseCoin, finishCoin);
                owner.session.roomId="";
                owner.showPage("lobby");
                owner.send(ProtocolMessageType.LIST_ROOMS);
            }
        }
    }
}
