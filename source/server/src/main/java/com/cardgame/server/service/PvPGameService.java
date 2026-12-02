package com.cardgame.server.service;

import com.cardgame.server.network.ProtocolMessageType;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;
import com.cardgame.server.model.Card;
import com.cardgame.server.model.GameResult;
import com.cardgame.server.model.Room;
import com.cardgame.server.network.ClientHandler;
import com.cardgame.server.repository.GameRepository;
import com.cardgame.server.repository.UserRepository;
import com.cardgame.server.util.Json;
import com.cardgame.server.util.TerminalLog;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.security.SecureRandom;
import static com.cardgame.server.MainServer.PAIR_COUNT;
import static com.cardgame.server.MainServer.BOARD_SIZE;
import static com.cardgame.server.MainServer.adjustCoins;
import static com.cardgame.server.MainServer.balance;
import static com.cardgame.server.MainServer.error;
import static com.cardgame.server.service.CardService.CARDS;
import static com.cardgame.server.service.CardService.CARD_CODES;
import static com.cardgame.server.service.CardService.toJson;

public final class PvPGameService {
    private static final int TURN_SECONDS = 60;
    private static final SecureRandom RANDOM = new SecureRandom();
    private final Room room;
    public PvPGameService(Room room) { this.room = room; }

    private ArrayNode strings(List<String> values) {
        ArrayNode result = Json.MAPPER.createArrayNode();
        for (String value : values) result.add(value);
        return result;
    }

    public void handleCancelPurchaseTimeout() {
        synchronized (room) {
        room.purchaseGeneration++;
        if(room.purchaseTimeout!=null){
            room.purchaseTimeout.cancel(false);
            room.purchaseTimeout=null;
        }

        }
    }
    public void handleRefundPurchases() {
        synchronized (room) {
        if(room.state.hasFlipped||room.purchasesRefunded)return;
        room.purchasesRefunded=true;
        for(int i=0;i<Math.min(2,room.players.size());i++){
            if(handleIsConfirmed(i)&&!room.owned[i].isEmpty()){
                int refund=room.owned[i].stream().mapToInt(c->CARDS.get(c).price).sum();
                if(refund>0){
                    adjustCoins(room.players.get(i).userId,refund);
                    ObjectNode update=Json.object(ProtocolMessageType.COINS_UPDATED);
                    update.put("coins",balance(room.players.get(i).userId));
                    room.players.get(i).send(update);
                }
            }
        }

        }
    }
    public void handleRpsChoice(ClientHandler h,String choice) {
        synchronized (room) {
        int i=room.index(h);
        if(i<0||!room.rpsPhaseStarted||!room.ready[0]||!room.ready[1]||room.started||room.offers[0].size()>0||room.pendingRpsWinner>=0)return;
        if(!Set.of("ROCK","PAPER","SCISSORS").contains(choice)){
            h.send(error("Lựa chọn không hợp lệ."));
            return;
        }
        if(room.rps[i]!=null){
            h.send(error("Bạn đã chọn oẳn tù tì rồi."));
            return;
        }
        room.rps[i]=choice;
        if(room.rps[0]==null||room.rps[1]==null){
            ObjectNode o=Json.object(ProtocolMessageType.RPS_WAIT);
            room.sendTo(i,o);
            return;
        }
        if(room.rps[0].equals(room.rps[1])){
            TerminalLog.log("GAME", "RPS tie room=" + room.id + " choices=" + room.rps[0]);
            room.rps[0]=room.rps[1]=null;
            room.broadcast(Json.object(ProtocolMessageType.RPS_TIE));
            return;
        }
        room.pendingRpsWinner=room.state.beats(room.rps[0],room.rps[1])?0:1;
        TerminalLog.log("GAME", "RPS result room=" + room.id + " "
                + room.players.get(0).username + "=" + room.rps[0] + ", "
                + room.players.get(1).username + "=" + room.rps[1]
                + ", winner=" + room.players.get(room.pendingRpsWinner).username);
        ObjectNode o=Json.object(ProtocolMessageType.RPS_RESULT);
        o.put("winner",room.players.get(room.pendingRpsWinner).username);
        o.put("youWin",false);
        room.sendTo(1-room.pendingRpsWinner,o);
        o.put("youWin",true);
        room.sendTo(room.pendingRpsWinner,o);

        }
    }
    public void handleChooseOrder(ClientHandler h,String order) {
        synchronized (room) {
        if(room.index(h)!=room.pendingRpsWinner||room.pendingRpsWinner<0||room.started)return;
        if(!order.equals("FIRST")&&!order.equals("SECOND")){
            h.send(error("Lựa chọn không hợp lệ."));
            return;
        }
        room.state.turn=order.equals("FIRST")?room.pendingRpsWinner:1-room.pendingRpsWinner;
        room.pendingRpsWinner=-1;
        ObjectNode picked=Json.object(ProtocolMessageType.ORDER_SELECTED);
        picked.put("firstPlayer",room.players.get(room.state.turn).username);
        picked.put("secondPlayer",room.players.get(1-room.state.turn).username);
        room.broadcast(picked);
        handleDealOffers();

        }
    }
    public void handleDealOffers() {
        synchronized (room) {
        if(room.started||room.cancelled||room.players.size()!=2)return;
        handleCancelPurchaseTimeout();
        room.purchasesRefunded=false;
        room.buyConfirmed0=room.buyConfirmed1=false;
        for(int i=0;i<2;i++){
            room.offers[i].clear();
            room.selected[i].clear();
            room.owned[i].clear();
            room.used[i].clear();
            room.coinsChange[i]=0;
            room.rankChange[i]=0;
            for(String[] group:CARD_CODES)room.offers[i].add(group[RANDOM.nextInt(group.length)]);
        }
        long generation=++room.purchaseGeneration;
        for(int i=0;i<2;i++){
            ObjectNode o=Json.object(ProtocolMessageType.CARD_OFFERS);
            ArrayNode a=Json.MAPPER.createArrayNode();
            for(String code:room.offers[i])a.add(toJson(CARDS.get(code)));
            o.set("cards",a);
            room.sendTo(i,o);
        }
        room.purchaseTimeout=GameService.TIMER.schedule(()->{
            synchronized(room){
                if(generation==room.purchaseGeneration&&!room.started&&!room.cancelled&&room.players.size()==2&&room.offers[0].size()>0&&room.offers[1].size()>0){
                    try {
                        handleAutoConfirm(0);
                        handleAutoConfirm(1);
                        handleCompletePurchases();
                    } catch (RuntimeException e) {
                        System.err.println("[TIMER] Purchase timeout failed for room " + room.id + ": " + e.getMessage());
                        RoomService.cancelWaiting(room, "Không thể hoàn tất bước mua thẻ. Vui lòng tạo phòng mới.");
                    }
                }
            }
        },32,TimeUnit.SECONDS);

        }
    }
    public void handleUpdateBuySelection(ClientHandler h,ArrayNode codes) {
        synchronized (room) {
        int i=room.index(h);
        if(i<0||room.started||room.offers[i].isEmpty()||handleIsConfirmed(i))return;
        List<String> list=new ArrayList<>();
        if(codes!=null)for(JsonNode e:codes){
            String code=e.asText();
            if(room.offers[i].contains(code)&&!list.contains(code)&&list.size()<2)list.add(code);
        }
        room.selected[i]=list;

        }
    }
    public boolean handleIsConfirmed(int i) {
        synchronized (room) {
        return i==0?room.buyConfirmed0:room.buyConfirmed1;

        }
    }
    public void handleConfirmBuy(ClientHandler h) {
        synchronized (room) {
        int i=room.index(h);
        if(i<0||room.started)return;
        if(handleIsConfirmed(i))return;
        if(!handleChargeSelection(i)){
            h.send(error("Bạn không đủ xu để mua các thẻ đã chọn."));
            room.selected[i].clear();
            return;
        }
        handleSetConfirmed(i);
        ObjectNode o=Json.object(ProtocolMessageType.BUY_CONFIRMED);
        o.put("coins",balance(room.players.get(i).userId));
        o.set("owned",strings(room.owned[i]));
        room.sendTo(i,o);
        if(room.buyConfirmed0&&room.buyConfirmed1)handleCompletePurchases();

        }
    }
    public boolean handleChargeSelection(int i) {
        synchronized (room) {
        int total=room.selected[i].stream().mapToInt(c->CARDS.get(c).price).sum();
        if(balance(room.players.get(i).userId)<total+10)return false;
        if(total>0)adjustCoins(room.players.get(i).userId,-total);
        room.coinsChange[i]-=total;
        room.owned[i].clear();
        room.owned[i].addAll(room.selected[i]);
        return true;

        }
    }
    public void handleSetConfirmed(int i) {
        synchronized (room) {
        if(i==0)room.buyConfirmed0=true;
        else room.buyConfirmed1=true;

        }
    }
    public void handleAutoConfirm(int i) {
        synchronized (room) {
        if(handleIsConfirmed(i))return;
        if(!handleChargeSelection(i))room.selected[i].clear();
        handleSetConfirmed(i);
        ObjectNode o=Json.object(ProtocolMessageType.BUY_CONFIRMED);
        o.put("coins",balance(room.players.get(i).userId));
        o.set("owned",strings(room.owned[i]));
        room.sendTo(i,o);

        }
    }
    public void handleCompletePurchases() {
        synchronized (room) {
        if(room.started||room.cancelled||room.players.size()!=2)return;
        handleCancelPurchaseTimeout();
        room.started=true;
        TerminalLog.log("GAME", "PvP started room=" + room.id + " players="
                + room.players.get(0).username + "," + room.players.get(1).username);
        for(int i=0;i<2;i++){
            room.playerUserIds[i]=room.players.get(i).userId;
            room.playerUsernames[i]=room.players.get(i).username;
        }
        room.state.turnHasFlipped=false;
        room.state.startTurnCardWindow=false;
        room.state.turnCardUsed=false;
        room.startedAt=LocalDateTime.now();
        List<Integer> symbols=new ArrayList<>();
        for(int i=0;i<32;i++)symbols.add(i);
        Collections.shuffle(symbols,RANDOM);
        List<Integer> deck=new ArrayList<>();
        for(int i=0;i<PAIR_COUNT;i++){
            int symbol=symbols.get(i);
            deck.add(symbol);
            deck.add(symbol);
        }
        Collections.shuffle(deck,RANDOM);
        for(int i=0;i<BOARD_SIZE;i++)room.state.cards[i]=deck.get(i);
        ObjectNode o=Json.object(ProtocolMessageType.GAME_START);
        o.put("player1",room.players.get(0).username);
        o.put("player2",room.players.get(1).username);
        o.put("currentPlayer",room.players.get(room.state.turn).username);
        o.put("boardSize",BOARD_SIZE);
        o.put("firstPlayer",room.players.get(room.state.turn).username);
        o.put("secondPlayer",room.players.get(1-room.state.turn).username);
        o.put("coins1",balance(room.players.get(0).userId));
        o.put("coins2",balance(room.players.get(1).userId));
        room.broadcast(o);
        for(int i=0;i<2;i++){
            ObjectNode p=Json.object(ProtocolMessageType.PRIVATE_CARDS);
            ArrayNode a=Json.MAPPER.createArrayNode();
            for(String c:room.owned[i])a.add(toJson(CARDS.get(c)));
            p.set("cards",a);
            room.sendTo(i,p);
        }
        handleStartTurn();

        }
    }
    public void handleFlip(ClientHandler h,int index) {
        synchronized (room) {
        int i=room.index(h);
        if(i<0||!room.started||room.finished||room.cancelled||i!=room.state.turn||room.state.promptPending||room.state.waitingShield){
            h.send(error("Chưa đến lượt hoặc hiện không thể lật bài."));
            return;
        }
        if(room.state.opened.size()>=2||index<0||index>=BOARD_SIZE||room.state.matched[index]||room.state.opened.contains(index)||index==room.state.lockedIndex){
            h.send(error("Lá bài không hợp lệ hoặc đang bị khóa."));
            return;
        }
        room.state.hasFlipped=true;
        room.state.turnHasFlipped=true;
        room.state.startTurnCardWindow=false;
        room.state.opened.add(index);
        TerminalLog.log("GAME", "Flip room=" + room.id + " player="
                + room.players.get(i).username + " position=" + index);
        ObjectNode reveal=Json.object(ProtocolMessageType.CARD_FLIP);
        reveal.put("index",index);
        reveal.put("value",room.state.cards[index]);
        reveal.put("by",room.players.get(i).username);
        room.broadcast(reveal);
        if(room.state.opened.size()==2){
            int a=room.state.opened.get(0),b=room.state.opened.get(1);
            boolean match=room.state.cards[a]==room.state.cards[b];
            TerminalLog.log("GAME", "Flip result room=" + room.id + " player="
                    + room.players.get(i).username + " positions=" + a + "," + b
                    + " matched=" + match);
            if(match){
                room.state.matched[a]=room.state.matched[b]=true;
                room.state.scores[i]++;
                room.state.matchedPairs++;
                if(room.state.bonusAttempt)room.state.bonusAttempt=false;
                if(i==0)room.state.curse0=false;
                else room.state.curse1=false;
            }
            ObjectNode result=Json.object(ProtocolMessageType.ROUND_RESULT);
            result.put("matched",match);
            result.put("score1",room.state.scores[0]);
            result.put("score2",room.state.scores[1]);
            result.put("indexA",a);
            result.put("indexB",b);
            result.put("player",room.players.get(i).username);
            result.put("currentPlayer",room.players.get(room.state.turn).username);
            result.put("player1",room.players.get(0).username);
            result.put("player2",room.players.get(1).username);
            room.broadcast(result);
            if(room.state.matchedPairs==PAIR_COUNT){
                handleFinish();
                return;
            }
            if(match){
                room.state.opened.clear();
                handleStartTurn();
            } else{
                GameService.TIMER.schedule(()->{
                    synchronized(room){
                        if(room.finished||room.cancelled||room.players.size()!=2||room.state.opened.size()!=2)return;room.state.opened.clear();ObjectNode reset=Json.object(ProtocolMessageType.BOARD_RESET);reset.put("currentPlayer",room.players.get(room.state.turn).username);room.broadcast(reset);handleEndTurnAfterMiss();
                    }
                }
                ,1500,TimeUnit.MILLISECONDS);
            }
        }

        }
    }
    public void handleStartTurn() {
        synchronized (room) {
        if(room.finished||room.cancelled)return;
        if(room.state.lockedIndex>=0&&room.state.lockedIndex<BOARD_SIZE&&room.state.matched[room.state.lockedIndex]){
            room.state.lockedIndex=-1;
            room.state.lockedPlayer=-1;
        }
        room.state.promptPending=false;
        room.state.startTurnCardWindow=!room.state.turnHasFlipped&&!room.state.turnCardUsed;
        if(room.state.startTurnCardWindow){
            List<String> available=new ArrayList<>();
            for(String c:room.owned[room.state.turn])if(!room.used[room.state.turn].contains(c)&&Set.of("A04","S01","S04").contains(c))available.add(c);
            if(!available.isEmpty())room.sendTo(room.state.turn,handleCardPrompt("TURN",available));
            else room.state.startTurnCardWindow=false;
        }
        handleScheduleTurnTimeout();
        handleNotifyTurn();

        }
    }
    public void handleNotifyTurn() {
        synchronized (room) {
        ObjectNode o=Json.object(ProtocolMessageType.TURN_CHANGED);
        o.put("currentPlayer",room.players.get(room.state.turn).username);
        o.put("score1",room.state.scores[0]);
        o.put("score2",room.state.scores[1]);
        o.put("lockedIndex",room.state.lockedIndex);
        long remainingNanos = room.turnDeadlineNanos - System.nanoTime();
        int remainingSeconds = room.turnDeadlineNanos <= 0 ? TURN_SECONDS
                : (int)Math.max(0, (remainingNanos + 999_999_999L) / 1_000_000_000L);
        o.put("turnSeconds",remainingSeconds);
        o.put("player1",room.players.get(0).username);
        o.put("player2",room.players.get(1).username);
        room.broadcast(o);

        }
    }
    public ObjectNode handleCardPrompt(String phase,List<String> codes) {
        synchronized (room) {
        ObjectNode o=Json.object(ProtocolMessageType.CARD_PROMPT);
        o.put("phase",phase);
        o.set("eligible",strings(codes));
        return o;

        }
    }
    public void handlePrompt(int player,String type,List<String> codes) {
        synchronized (room) {
        room.state.promptPending=true;
        room.state.promptType=type;
        room.sendTo(player,handleCardPrompt(type,codes));

        }
    }
    public void handleSkipCard(ClientHandler h) {
        synchronized (room) {
        int i=room.index(h);
        if(i!=room.state.turn||!room.state.promptPending)return;
        boolean end=room.state.promptType.equals("END_TURN");
        room.state.promptPending=false;
        if(end){
            handleApplyCurseSkip(i);
            handlePassTurn();
        } else handleNotifyTurn();

        }
    }
    public void handleUseCard(ClientHandler h,String code,int targetIndex) {
        synchronized (room) {
        int i=room.index(h);
        boolean endPrompt=room.state.promptPending&&room.state.promptType.equals("END_TURN");
        boolean startPrompt=room.state.startTurnCardWindow&&!room.state.turnHasFlipped&&!room.state.turnCardUsed;
        if(i!=room.state.turn||(!endPrompt&&!startPrompt)||!room.owned[i].contains(code)||room.used[i].contains(code)
        ||(startPrompt&&!Set.of("A04","S01","S04").contains(code))
        ||(endPrompt&&!Set.of("A01","A02","A03","A04","S03").contains(code))){
            h.send(error("Không thể sử dụng thẻ này."));
            return;
        }
        Card card=CARDS.get(code);
        if(card==null||card.category.equals("LUCK")){
            h.send(error("Thẻ không hợp lệ."));
            return;
        }
        if(code.equals("A02")&&(room.state.matchedPairs>=PAIR_COUNT-1||targetIndex<0||targetIndex>=BOARD_SIZE||room.state.matched[targetIndex]||room.state.opened.contains(targetIndex)||targetIndex==room.state.lockedIndex)){
            h.send(error(room.state.matchedPairs>=PAIR_COUNT-1
                ? "Không thể khóa bài khi chỉ còn một cặp cuối cùng."
                : "Hãy chọn một lá úp chưa ghép để khóa."));
            return;
        }
        if(code.equals("S01")&&(targetIndex<0||targetIndex>=BOARD_SIZE||room.state.matched[targetIndex]||room.state.opened.contains(targetIndex)||targetIndex==room.state.lockedIndex)){
            h.send(error("Hãy chọn một lá úp để xem."));
            return;
        }
        String usedPhase=endPrompt?"END_TURN":"TURN";
        room.state.promptPending=false;
        room.state.startTurnCardWindow=false;
        if(usedPhase.equals("END_TURN")&&!code.equals("S03"))handleApplyCurseSkip(i);
        room.used[i].add(code);
        room.state.turnCardUsed=true;
        TerminalLog.log("GAME", "Skill used room=" + room.id + " player="
                + room.players.get(i).username + " card=" + code
                + (targetIndex >= 0 ? " targetPosition=" + targetIndex : ""));
        ObjectNode notice=Json.object(ProtocolMessageType.CARD_USED);
        notice.put("player",room.players.get(i).username);
        notice.put("code",code);
        notice.put("name",card.name);
        room.broadcast(notice);
        switch(code){
            case "A01","A02","A03" -> handleAttack(i,code,targetIndex);
            case "A04" -> {
                handleShuffleHidden();
                if(usedPhase.equals("END_TURN"))handlePassTurn();
                else handleNotifyTurn();
            }
            case "S01" -> {
                ObjectNode p=Json.object(ProtocolMessageType.PRIVATE_REVEAL);
                p.put("index",targetIndex);
                p.put("value",room.state.cards[targetIndex]);
                room.sendTo(i,p);
                handleNotifyTurn();
            }
            case "S03" -> {
                room.state.bonusAttempt=true;
                room.broadcast(Json.object(ProtocolMessageType.BONUS_ATTEMPT));
                handleNotifyTurn();
            }
            case "S04" -> {
                if(RANDOM.nextInt(100)<75){
                    int[] pair=room.state.randomPair(BOARD_SIZE);
                    if(pair!=null){
                        for(int x:pair){
                            room.state.matched[x]=true;
                            ObjectNode f=Json.object(ProtocolMessageType.CARD_FLIP);
                            f.put("index",x);
                            f.put("value",room.state.cards[x]);
                            f.put("by","Ngôi sao may mắn");
                            room.broadcast(f);
                        }
                        room.state.scores[i]++;
                        room.state.matchedPairs++;
                        if(i==0)room.state.curse0=false;
                        else room.state.curse1=false;
                        ObjectNode s=Json.object(ProtocolMessageType.LUCKY_PAIR);
                        s.put("player",room.players.get(i).username);
                        s.put("indexA",pair[0]);
                        s.put("indexB",pair[1]);
                        room.broadcast(s);
                        if(room.state.matchedPairs==PAIR_COUNT){
                            handleFinish();
                            return;
                        }
                    } else room.broadcast(Json.object(ProtocolMessageType.CARD_FAILED));
                } else room.broadcast(Json.object(ProtocolMessageType.CARD_FAILED));
                handleNotifyTurn();
            }
            default -> handleNotifyTurn();
        }

        }
    }
    public void handleAttack(int attacker,String code,int targetIndex) {
        synchronized (room) {
        int target=1-attacker;
        if(room.owned[target].contains("S02")&&!room.used[target].contains("S02")){
            room.state.waitingShield=true;
            room.state.pendingAttack=code;
            room.state.pendingAttacker=attacker;
            room.state.pendingAttackIndex=targetIndex;
            ObjectNode ask=Json.object(ProtocolMessageType.SHIELD_PROMPT);
            ask.put("attacker",room.players.get(attacker).username);
            ask.put("code",code);
            room.sendTo(target,ask);
        } else handleApplyAttack(attacker,code,targetIndex);

        }
    }
    public void handleShieldResponse(ClientHandler h,boolean use) {
        synchronized (room) {
        int i=room.index(h);
        if(!room.state.waitingShield||i<0||i==room.state.pendingAttacker)return;
        String code=room.state.pendingAttack;
        int attacker=room.state.pendingAttacker;
        int targetIndex=room.state.pendingAttackIndex;
        room.state.waitingShield=false;
        room.state.pendingAttack="";
        room.state.pendingAttacker=-1;
        room.state.pendingAttackIndex=-1;
        if(use&&room.owned[i].contains("S02")&&!room.used[i].contains("S02")){
            room.used[i].add("S02");
            ObjectNode usedNotice=Json.object(ProtocolMessageType.CARD_USED);
            usedNotice.put("player",room.players.get(i).username);
            usedNotice.put("code","S02");
            usedNotice.put("name",CARDS.get("S02").name);
            room.broadcast(usedNotice);
            ObjectNode o=Json.object(ProtocolMessageType.SHIELD_BLOCKED);
            o.put("player",room.players.get(i).username);
            room.broadcast(o);
            handlePassTurn();
        } else handleApplyAttack(attacker,code,targetIndex);

        }
    }
    public void handleApplyAttack(int attacker,String code,int targetIndex) {
        synchronized (room) {
        int target=1-attacker;
        ObjectNode o=Json.object(ProtocolMessageType.CARD_EFFECT);
        o.put("code",code);
        o.put("target",room.players.get(target).username);
        switch(code){
            case "A01" -> {
                if(room.state.lockedPlayer==attacker){
                    room.state.lockedIndex=-1;
                    room.state.lockedPlayer=-1;
                }
                room.state.turn=attacker;
                room.state.turnCardUsed=false;
                room.state.turnHasFlipped=false;
                room.state.startTurnCardWindow=false;
                o.put("message",room.players.get(target).username+" bị đóng băng và mất lượt.");
            }
            case "A02" -> {
                room.state.lockedIndex=targetIndex;
                room.state.lockedPlayer=target;
                o.put("index",targetIndex);
                o.put("message",room.players.get(target).username+" bị khóa một lá bài trong lượt kế tiếp.");
            }
            case "A03" -> {
                if(target==0)room.state.curse0=true;
                else room.state.curse1=true;
                o.put("message",room.players.get(target).username+" bị nguyền trong lượt kế tiếp.");
            }
        }
        room.broadcast(o);
        if(code.equals("A01")){
            handleStartTurn();
        } else if(code.equals("A02")||code.equals("A03")){
            handlePassTurn();
        }

        }
    }
    public void handleShuffleHidden() {
        synchronized (room) {
        List<Integer> hidden=new ArrayList<>();
        for(int i=0;i<BOARD_SIZE;i++)if(!room.state.matched[i]&&!room.state.opened.contains(i))hidden.add(i);
        if(hidden.size()<2)return;
        Collections.shuffle(hidden,RANDOM);
        int a=hidden.get(0),b=hidden.get(1),t=room.state.cards[a];
        room.state.cards[a]=room.state.cards[b];
        room.state.cards[b]=t;
        room.broadcast(Json.object(ProtocolMessageType.BOARD_SHUFFLED));

        }
    }
    public void handleEndTurnAfterMiss() {
        synchronized (room) {
        int current=room.state.turn;
        if(room.state.bonusAttempt){
            room.state.bonusAttempt=false;
            handleApplyCurseSkip(current);
            handlePassTurn();
            return;
        }
        List<String> eligible=new ArrayList<>();
        if(!room.state.turnCardUsed)for(String c:room.owned[current])if(!room.used[current].contains(c)&&Set.of("A01","A02","A03","A04","S03").contains(c))eligible.add(c);
        if(!eligible.isEmpty())handlePrompt(current,"END_TURN",eligible);
        else{
            handleApplyCurseSkip(current);
            handlePassTurn();
        }

        }
    }
    public void handleApplyCurseSkip(int player) {
        synchronized (room) {
        if(player==0&&room.state.curse0){
            room.state.curse0=false;
            room.state.skipNext0=true;
        } else if(player==1&&room.state.curse1){
            room.state.curse1=false;
            room.state.skipNext1=true;
        }

        }
    }
    public void handlePassTurn() {
        synchronized (room) {
        int old=room.state.turn;
        if(room.state.bonusAttempt){
            room.state.bonusAttempt=false;
        }
        if(room.state.lockedPlayer==old){
            room.state.lockedIndex=-1;
            room.state.lockedPlayer=-1;
        }
        room.state.turn=1-room.state.turn;
        room.state.turnHasFlipped=false;
        room.state.startTurnCardWindow=false;
        boolean skip=room.state.turn==0?room.state.skipNext0:room.state.skipNext1;
        if(skip){
            if(room.state.turn==0)room.state.skipNext0=false;
            else room.state.skipNext1=false;
            room.state.turn=old;
            ObjectNode o=Json.object(ProtocolMessageType.TURN_SKIPPED);
            o.put("player",room.players.get(1-old).username);
            room.broadcast(o);
        }
        room.state.turnCardUsed=false;
        handleStartTurn();

        }
    }
    public void handleFinish() {
        synchronized (room) {
        if(room.finished||room.players.size()!=2)return;
        handleCancelTurnTimeout();
        int winner=room.state.scores[0]==room.state.scores[1]?-1:(room.state.scores[0]>room.state.scores[1]?0:1);
        int[] requestedCoins={0,0};
        int[] points={0,0};
        if(winner<0){
            requestedCoins[0]=requestedCoins[1]=10;
        }else{
            int loser=1-winner;
            requestedCoins[winner]=15;
            requestedCoins[loser]=-10;
            String luck=room.owned[winner].stream().filter(c->c.startsWith("L")).findFirst().orElse("");
            if(luck.equals("L01"))requestedCoins[winner]+=10;
            else if(luck.equals("L02")&&RANDOM.nextBoolean())requestedCoins[winner]+=20;
            else if(luck.equals("L03"))requestedCoins[winner]+=15;
            String loserLuck=room.owned[loser].stream().filter(c->c.startsWith("L")).findFirst().orElse("");
            if(loserLuck.equals("L04")&&RANDOM.nextBoolean())requestedCoins[loser]=0;
            points[winner]=5;
        }
        int[] purchaseChanges={room.coinsChange[0],room.coinsChange[1]};
        GameRepository.Settlement settlement;
        try{
            settlement=GameRepository.settle(new GameResult(room.id,room.playerUserIds[0],room.playerUserIds[1],
                room.state.scores[0],room.state.scores[1],"COMPLETED",null,
                requestedCoins[0],requestedCoins[1],room.coinsChange[0],room.coinsChange[1],
                points[0],points[1],room.startedAt));
        }catch(Exception e){
            room.finished=true;
            handleRefundFailedSettlementPurchases();
            handleNotifySettlementFailure(e);
            handleCleanupFinishedRoom();
            return;
        }
        room.finished=true;
        int[] applied=settlement.coinChanges();
        int[] netChanges=settlement.netCoinChanges();
        int[] balances=settlement.balances();
        TerminalLog.log("GAME", "PvP finished room=" + room.id + " winner="
                + (winner < 0 ? "DRAW" : room.players.get(winner).username)
                + " score=" + room.state.scores[0] + "-" + room.state.scores[1]
                + " points=" + points[0] + "," + points[1]
                + " coins=" + applied[0] + "," + applied[1]);
        for(int i=0;i<2;i++){
            room.coinsChange[i]=netChanges[i];
            room.rankChange[i]=points[i];
        }
        ObjectNode o=Json.object(ProtocolMessageType.GAME_OVER);
        o.put("score1",room.state.scores[0]);
        o.put("score2",room.state.scores[1]);
        o.put("winner",winner<0?"DRAW":room.players.get(winner).username);
        o.put("player1",room.players.get(0).username);
        o.put("player2",room.players.get(1).username);
        o.put("coin1",applied[0]);
        o.put("coin2",applied[1]);
        o.put("purchaseCoin1",purchaseChanges[0]);
        o.put("purchaseCoin2",purchaseChanges[1]);
        o.put("finishCoin1",applied[0]);
        o.put("finishCoin2",applied[1]);
        o.put("netCoin1",netChanges[0]);
        o.put("netCoin2",netChanges[1]);
        o.put("rank1",points[0]);
        o.put("rank2",points[1]);
        o.put("coins1",balances[0]);
        o.put("coins2",balances[1]);
        room.broadcast(o);
        handleCleanupFinishedRoom();

        }
    }
    public void handleCancelMatch(ClientHandler quitter,String reason) {
        synchronized (room) {
        if(room.finished||room.cancelled||room.players.size()!=2)return;
        handleCancelTurnTimeout();
        int q=room.index(quitter);
        if(q<0)q=0;
        int[] purchaseChanges={room.coinsChange[0],room.coinsChange[1]};
        int[] requested={0,0};
        requested[q]=-10;
        requested[1-q]=-purchaseChanges[1-q];
        GameRepository.Settlement settlement;
        try{
            settlement=GameRepository.settle(new GameResult(room.id,room.playerUserIds[0],room.playerUserIds[1],
                room.state.scores[0],room.state.scores[1],"CANCELLED",reason,
                requested[0],requested[1],room.coinsChange[0],room.coinsChange[1],0,0,room.startedAt));
        }catch(Exception e){
            room.cancelled=true;
            handleRefundFailedSettlementPurchases();
            handleNotifySettlementFailure(e);
            handleCleanupFinishedRoom();
            return;
        }
        room.cancelled=true;
        int[] applied=settlement.coinChanges();
        int[] netChanges=settlement.netCoinChanges();
        TerminalLog.log("GAME", "PvP cancelled room=" + room.id + " quitter="
                + room.players.get(q).username + " reason=" + reason
                + " coins=" + applied[0] + "," + applied[1]);
        for(int i=0;i<2;i++)room.coinsChange[i]=netChanges[i];
        ObjectNode o=Json.object(ProtocolMessageType.MATCH_CANCELLED);
        o.put("reason",reason);
        o.put("quitter",room.players.get(q).username);
        o.put("player1",room.players.get(0).username);
        o.put("player2",room.players.get(1).username);
        o.put("coin1",applied[0]);
        o.put("coin2",applied[1]);
        // Xu mua thẻ: người thoát vẫn bị trừ, người ở lại hiển thị 0
        o.put("purchaseCoin1", q == 0 ? purchaseChanges[0] : 0);
        o.put("purchaseCoin2", q == 1 ? purchaseChanges[1] : 0);

        // Trận bị hủy nên không cộng xu hoàn thành
        o.put("finishCoin1", 0);
        o.put("finishCoin2", 0);
        o.put("coins1",settlement.balances()[0]);
        o.put("coins2",settlement.balances()[1]);
        room.broadcast(o);
        handleCleanupFinishedRoom();

        }
    }
    public void handleRefundFailedSettlementPurchases() {
        synchronized (room) {
        for(int i=0;i<2;i++){
            int refund=-Math.min(0,room.coinsChange[i]);
            if(refund>0&&room.playerUserIds[i]>0){
                try {
                    UserRepository.adjustCoins(room.playerUserIds[i],refund);
                    room.coinsChange[i]=0;
                } catch (RuntimeException refundError) {
                    System.err.println("[DB] Purchase refund failed for user " + room.playerUserIds[i] + ": " + refundError.getMessage());
                }
            }
        }

        }
    }
    public void handleCancelTurnTimeout() {
        synchronized (room) {
        room.turnGeneration++;
        if(room.turnTimeout!=null){
            room.turnTimeout.cancel(false);
            room.turnTimeout=null;
        }
        room.turnDeadlineNanos=0;

        }
    }
    public void handleScheduleTurnTimeout() {
        synchronized (room) {
        handleCancelTurnTimeout();
        long generation=++room.turnGeneration;
        room.turnDeadlineNanos=System.nanoTime()+TimeUnit.SECONDS.toNanos(TURN_SECONDS);
        room.turnTimeout=GameService.TIMER.schedule(()->{
            synchronized(room){
                if(generation!=room.turnGeneration||!room.started||room.finished||room.cancelled||room.players.size()!=2)return;
                room.turnTimeout=null;
                room.turnDeadlineNanos=0;
                try {
                    if(room.state.waitingShield){
                        int target=1-room.state.pendingAttacker;
                        handleShieldResponse(room.players.get(target),false);
                        return;
                    }
                    int timedOutPlayer=room.state.turn;
                    TerminalLog.log("GAME", "Turn timeout room=" + room.id
                            + " player=" + room.players.get(timedOutPlayer).username);
                    room.state.promptPending=false;
                    room.state.promptType="";
                    room.state.startTurnCardWindow=false;
                    room.state.turnCardUsed=true;
                    if(!room.state.opened.isEmpty()){
                        room.state.opened.clear();
                        ObjectNode reset=Json.object(ProtocolMessageType.BOARD_RESET);
                        reset.put("currentPlayer",room.players.get(timedOutPlayer).username);
                        room.broadcast(reset);
                    }
                    handleApplyCurseSkip(timedOutPlayer);
                    ObjectNode timeout=Json.object(ProtocolMessageType.TURN_TIMEOUT);
                    timeout.put("player",room.players.get(timedOutPlayer).username);
                    room.broadcast(timeout);
                    handlePassTurn();
                } catch (RuntimeException e) {
                    System.err.println("[TIMER] Turn timeout failed for room " + room.id + ": " + e.getMessage());
                    if(room.started&&!room.finished&&!room.cancelled&&room.players.size()==2) handleScheduleTurnTimeout();
                }
            }
        },TURN_SECONDS,TimeUnit.SECONDS);

        }
    }
    public void handleNotifySettlementFailure(Exception e) {
        synchronized (room) {
        System.err.println("[DB] Match settlement failed for room "+room.id+": "+e.getMessage());
        ObjectNode failed=Json.object(ProtocolMessageType.MATCH_CANCELLED);
        failed.put("reason","Không thể lưu kết quả trận đấu do lỗi cơ sở dữ liệu. Trận đã được đóng; vui lòng kiểm tra số dư.");
        if(room.players.size()==2){
            failed.put("player1",room.players.get(0).username);
            failed.put("player2",room.players.get(1).username);
            try { failed.put("coins1",UserRepository.findCoins(room.playerUserIds[0])); }
            catch(RuntimeException ignored) { failed.put("coins1",-1); }
            try { failed.put("coins2",UserRepository.findCoins(room.playerUserIds[1])); }
            catch(RuntimeException ignored) { failed.put("coins2",-1); }
        }
        failed.put("coin1",0);
        failed.put("coin2",0);
        failed.put("purchaseCoin1",0);
        failed.put("purchaseCoin2",0);
        failed.put("finishCoin1",0);
        failed.put("finishCoin2",0);
        room.broadcast(failed);

        }
    }
    public void handleCleanupFinishedRoom() {
        synchronized (room) {
        handleCancelPurchaseTimeout();
        handleCancelTurnTimeout();
        for(ClientHandler h:new ArrayList<>(room.players))h.room=null;
        room.players.clear();
        RoomRegistry.all().remove(room.id,room);
        RoomService.broadcastLobby();

        }
    }
}
