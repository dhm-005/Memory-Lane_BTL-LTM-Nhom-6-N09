package com.cardgame.server.service;


import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;
import com.cardgame.server.network.ClientHandler;
import com.cardgame.server.model.Room;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
public final class GameService {
    public static final ScheduledExecutorService TIMER = Executors.newScheduledThreadPool(4);
    private GameService() {
    }
    private static Room room(ClientHandler c){
        return c.room;
    }
    public static void rpsChoice(ClientHandler c,String v){
        if(room(c)!=null)room(c).pvpGameService().handleRpsChoice(c,v);
    }
    public static void chooseOrder(ClientHandler c,String v){
        if(room(c)!=null)room(c).pvpGameService().handleChooseOrder(c,v);
    }
    public static void updateBuySelection(ClientHandler c,ObjectNode m){
        if(room(c)!=null&&m!=null&&m.get("codes") instanceof ArrayNode codes){
            room(c).pvpGameService().handleUpdateBuySelection(c,codes);
        }
    }
    public static void confirmBuy(ClientHandler c){
        if(room(c)!=null)room(c).pvpGameService().handleConfirmBuy(c);
    }
    public static void flip(ClientHandler c,int i){
        if(room(c)!=null)room(c).pvpGameService().handleFlip(c,i);
    }
    public static void useCard(ClientHandler c,String code,int i){
        if(room(c)!=null)room(c).pvpGameService().handleUseCard(c,code,i);
    }
    public static void skipCard(ClientHandler c){
        if(room(c)!=null)room(c).pvpGameService().handleSkipCard(c);
    }
    public static void shieldResponse(ClientHandler c,boolean use){
        if(room(c)!=null)room(c).pvpGameService().handleShieldResponse(c,use);
    }
    public static void leaveMatch(ClientHandler c){
        if(room(c)!=null)room(c).leaveByChoice(c);
    }
    public static void cancelPurchaseTimeout(Room room) { room.pvpGameService().handleCancelPurchaseTimeout(); }
    public static void refundPurchases(Room room) { room.pvpGameService().handleRefundPurchases(); }
}
