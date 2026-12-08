package com.cardgame.server.model;


import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ScheduledFuture;

import static com.cardgame.server.MainServer.BOARD_SIZE;
import com.cardgame.server.network.ClientHandler;
import com.cardgame.server.network.ProtocolMessageType;
import com.cardgame.server.service.PvPGameService;
import com.cardgame.server.service.RoomService;
import com.cardgame.server.util.Json;

import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;
public final class Room {
    public final Match state = new Match(BOARD_SIZE);
    public final String id;
    public final List<ClientHandler> players=new ArrayList<>(2);
    public final boolean[] ready={
        false,false
    };
    public final String[] rps={
        null,null
    };
    public final List<String>[] offers=new List[]{
        new ArrayList<>(),new ArrayList<>()
    };
    public final List<String>[] selected=new List[]{
        new ArrayList<>(),new ArrayList<>()
    };
    public final List<String>[] owned=new List[]{
        new ArrayList<>(),new ArrayList<>()
    };
    public final Set<String>[] used=new Set[]{
        new HashSet<>(),new HashSet<>()
    };
    public final int[] coinsChange={
        0,0
    };
    public final int[] rankChange={
        0,0
    };
    public int pendingRpsWinner=-1;
    public boolean started=false,finished=false,cancelled=false,buyConfirmed0=false,buyConfirmed1=false;
    public boolean joinReserved=false;
    public LocalDateTime startedAt;
    public ScheduledFuture<?> purchaseTimeout;
    public ScheduledFuture<?> turnTimeout;
    public long purchaseGeneration;
    public long turnGeneration;
    public long turnDeadlineNanos;
    public boolean purchasesRefunded;
    public boolean rpsPhaseStarted;
    public final int[] playerUserIds = {-1, -1};
    public final String[] playerUsernames = {"", ""};
    private final PvPGameService pvpGameService = new PvPGameService(this);
    public Room(String id){
        this.id=id;
    }
    public PvPGameService pvpGameService(){ return pvpGameService; }
    public int index(ClientHandler h){
        return players.indexOf(h);
    }
    public void broadcast(ObjectNode o){
        for(ClientHandler h:new ArrayList<>(players))h.send(o);
    }
    public void sendTo(int i,ObjectNode o){
        if(i>=0&&i<players.size())players.get(i).send(o);
    }
    public void broadcastLobbyState(){
        ObjectNode o=Json.object(ProtocolMessageType.ROOM_STATE);
        o.put("roomId",id);
        for(int i=0;i<2;i++){
            o.put("player"+(i+1),i<players.size()?players.get(i).username:"");
            o.put("ready"+(i+1),ready[i]);
        }
        broadcast(o);
    }
    public synchronized void setReady(ClientHandler h,boolean value) { RoomService.setReady(this, h, value); }
    public synchronized void cancelWaiting(String reason) { RoomService.cancelWaiting(this, reason); }
    public synchronized void leaveWaiting(ClientHandler leaver) { RoomService.leaveWaiting(this, leaver); }
    public synchronized void playerDisconnected(ClientHandler h) { RoomService.playerDisconnected(this, h); }
    public synchronized void leaveByChoice(ClientHandler h) { RoomService.leaveByChoice(this, h); }
    private void cancelPurchaseTimeout() { pvpGameService.handleCancelPurchaseTimeout(); }
    public synchronized void refundPurchases() { pvpGameService.handleRefundPurchases(); }
    public synchronized void rpsChoice(ClientHandler h,String choice) { pvpGameService.handleRpsChoice(h, choice); }

    public synchronized void chooseOrder(ClientHandler h,String order) { pvpGameService.handleChooseOrder(h, order); }
    public synchronized void dealOffers() { pvpGameService.handleDealOffers(); }
    public synchronized void updateBuySelection(ClientHandler h,ArrayNode codes) { pvpGameService.handleUpdateBuySelection(h, codes); }
    public synchronized boolean isConfirmed(int i) { return pvpGameService.handleIsConfirmed(i); }
    public synchronized void confirmBuy(ClientHandler h) { pvpGameService.handleConfirmBuy(h); }
    public synchronized boolean chargeSelection(int i) { return pvpGameService.handleChargeSelection(i); }
    public synchronized void setConfirmed(int i) { pvpGameService.handleSetConfirmed(i); }
    public synchronized void autoConfirm(int i) { pvpGameService.handleAutoConfirm(i); }
    public synchronized void completePurchases() { pvpGameService.handleCompletePurchases(); }
    ArrayNode strings(List<String> list){
        ArrayNode a=Json.MAPPER.createArrayNode();
        for(String s:list)a.add(s);
        return a;
    }
    public synchronized void flip(ClientHandler h,int index) { pvpGameService.handleFlip(h, index); }
    public synchronized void startTurn() { pvpGameService.handleStartTurn(); }
    public synchronized void notifyTurn() { pvpGameService.handleNotifyTurn(); }
    public synchronized ObjectNode cardPrompt(String phase,List<String> codes) { return pvpGameService.handleCardPrompt(phase, codes); }
    public synchronized void prompt(int player,String type,List<String> codes) { pvpGameService.handlePrompt(player, type, codes); }
    public synchronized void skipCard(ClientHandler h) { pvpGameService.handleSkipCard(h); }
    public synchronized void useCard(ClientHandler h,String code,int targetIndex) { pvpGameService.handleUseCard(h, code, targetIndex); }
    public synchronized void attack(int attacker,String code,int targetIndex) { pvpGameService.handleAttack(attacker, code, targetIndex); }
    public synchronized void shieldResponse(ClientHandler h,boolean use) { pvpGameService.handleShieldResponse(h, use); }
    public synchronized void applyAttack(int attacker,String code,int targetIndex) { pvpGameService.handleApplyAttack(attacker, code, targetIndex); }
    public synchronized void shuffleHidden() { pvpGameService.handleShuffleHidden(); }

    public synchronized void endTurnAfterMiss() { pvpGameService.handleEndTurnAfterMiss(); }
    public synchronized void applyCurseSkip(int player) { pvpGameService.handleApplyCurseSkip(player); }
    public synchronized void passTurn() { pvpGameService.handlePassTurn(); }

    public synchronized void finish() { pvpGameService.handleFinish(); }

    public synchronized void cancelMatch(ClientHandler quitter,String reason) { pvpGameService.handleCancelMatch(quitter, reason); }

    private void refundFailedSettlementPurchases() { pvpGameService.handleRefundFailedSettlementPurchases(); }

    private void cancelTurnTimeout() { pvpGameService.handleCancelTurnTimeout(); }

    private void scheduleTurnTimeout() { pvpGameService.handleScheduleTurnTimeout(); }

    private void notifySettlementFailure(Exception e) { pvpGameService.handleNotifySettlementFailure(e); }

    private void cleanupFinishedRoom() { pvpGameService.handleCleanupFinishedRoom(); }
}
