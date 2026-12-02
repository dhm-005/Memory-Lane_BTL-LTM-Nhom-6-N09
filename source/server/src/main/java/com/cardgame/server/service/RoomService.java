package com.cardgame.server.service;


import com.cardgame.server.network.ProtocolMessageType;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;
import com.cardgame.server.model.Room;
import com.cardgame.server.network.ClientHandler;
import com.cardgame.server.util.Json;
import com.cardgame.server.util.TerminalLog;
import java.util.ArrayList;
import java.util.concurrent.ThreadLocalRandom;
import static com.cardgame.server.MainServer.balance;
import static com.cardgame.server.MainServer.error;
import com.cardgame.server.network.OnlineUsers;
import com.cardgame.server.repository.UserRepository;
public final class RoomService {
    private RoomService() {
    }
    private static ObjectNode roomsMessage(){
        ObjectNode o=Json.object(ProtocolMessageType.ROOMS);
        ArrayNode a=Json.MAPPER.createArrayNode();
        for(Room r:RoomRegistry.all().values())synchronized(r){
            if(!r.started&&!r.cancelled&&!r.joinReserved&&r.players.size()==1){
                ObjectNode x=Json.MAPPER.createObjectNode();
                x.put("roomId",r.id);
                x.put("host",r.players.get(0).username);
                x.put("players",1);
                a.add(x);
            }
        }
        o.set("rooms",a);
        return o;
    }
    public static void listRooms(ClientHandler client){
        client.send(roomsMessage());
    }
    public static void createRoom(ClientHandler client){
        if(client.userId<=0){
            client.send(error("Hãy đăng nhập trước."));
            return;
        }
        if(UserRepository.findCoins(client.userId)<10){
            client.send(error("Bạn cần có ít nhất 10 xu để tạo phòng 1v1."));
            return;
        }
        if(client.room!=null)client.room.leaveWaiting(client);
        Room created=null;
        int firstId=ThreadLocalRandom.current().nextInt(1000,10000);
        for(int attempt=0;attempt<9000;attempt++){
            int numericId=1000+((firstId-1000+attempt)%9000);
            String id=String.format("%04d",numericId);
            Room candidate=new Room(id);
            if(RoomRegistry.all().putIfAbsent(id,candidate)==null){
                created=candidate;
                break;
            }
        }
        if(created==null){
            client.send(error("Không thể tạo phòng lúc này. Vui lòng thử lại."));
            return;
        }
        synchronized(created){
            created.players.add(client);
            client.room=created;
        }
        sendRoomJoined(client,true);
        TerminalLog.log("ROOM", "Created room=" + created.id + " host=" + client.username);
        broadcastLobby();
    }
    public static void broadcastLobby(){
        for(ClientHandler h:OnlineUsers.all().values())h.send(Json.object(ProtocolMessageType.LOBBY_UPDATE));
    }
    public static void sendRoomJoined(ClientHandler client,boolean host){
        ObjectNode o=Json.object(ProtocolMessageType.ROOM_JOINED);
        o.put("roomId",client.room.id);
        o.put("host",host);
        client.send(o);
    }
    public static void joinRoom(ClientHandler client,String id){
        if(client.userId<=0){
            client.send(error("Hãy đăng nhập trước."));
            return;
        }
        if(UserRepository.findCoins(client.userId)<10){
            client.send(error("Bạn cần có ít nhất 10 xu để tham gia phòng 1v1."));
            return;
        }
        Room r=RoomRegistry.all().get(id);
        if(r==null){
            client.send(error("Không tìm thấy phòng."));
            return;
        }
        if(client.room==r){
            client.send(error("Bạn đang ở trong phòng này rồi."));
            return;
        }
        synchronized(r){
            if(RoomRegistry.all().get(id)!=r || r.started || r.cancelled || r.joinReserved || r.players.size()!=1){
                client.send(error("Phòng đã đủ người hoặc không còn hoạt động."));
                return;
            }
            r.joinReserved=true;
        }
        Room oldRoom=client.room;
        try {
            if(oldRoom!=null)oldRoom.leaveWaiting(client);
        } catch (RuntimeException e) {
            synchronized(r){ r.joinReserved=false; }
            client.send(error("Không thể rời phòng hiện tại. Vui lòng thử lại."));
            return;
        }
        synchronized(r){
            if(RoomRegistry.all().get(id)!=r || r.started || r.cancelled || r.players.size()!=1){
                r.joinReserved=false;
                client.send(error("Phòng đã thay đổi trạng thái. Vui lòng thử lại."));
                return;
            }
            r.players.add(client);
            r.joinReserved=false;
            client.room=r;
            sendRoomJoined(client,false);
            TerminalLog.log("ROOM", "Player joined room=" + r.id + " username=" + client.username);
            r.broadcastLobbyState();
            broadcastLobby();
        }
    }
    public static void setReady(ClientHandler client, boolean ready) {
        if (client.room != null) client.room.setReady(client, ready);
    }
    public static void leave(ClientHandler client) {
        if (client.room != null) client.room.leaveWaiting(client);
    }
    public static void setReady(Room room, ClientHandler h,boolean value) {
        synchronized (room) {
        int i=room.index(h);
        if(i<0||room.started||room.cancelled||room.rpsPhaseStarted)return;
        room.ready[i]=value;
        TerminalLog.log("ROOM", "Player " + h.username + " " + (value ? "ready" : "not ready")
                + " in room=" + room.id);
        room.broadcastLobbyState();
        if(room.players.size()==2&&room.ready[0]&&room.ready[1]){
            if(UserRepository.findCoins(room.players.get(0).userId)<10 || UserRepository.findCoins(room.players.get(1).userId)<10){
                room.ready[0]=room.ready[1]=false;
                room.broadcastLobbyState();
                room.broadcast(error("Mỗi người chơi cần có ít nhất 10 xu để bắt đầu trận 1v1."));
                return;
            }
            room.rpsPhaseStarted=true;
            TerminalLog.log("GAME", "RPS phase started in room=" + room.id);
            ObjectNode o=Json.object(ProtocolMessageType.RPS_START);
            room.broadcast(o);
        }

        }
    }
    public static void cancelWaiting(Room room, String reason) {
        synchronized (room) {
        if(room.cancelled||room.started&&room.state.hasFlipped)return;
        GameService.cancelPurchaseTimeout(room);
        GameService.refundPurchases(room);
        room.cancelled=true;
        TerminalLog.log("ROOM", "Room cancelled room=" + room.id + " reason=" + reason);
        for(ClientHandler h:new ArrayList<>(room.players)){
            h.room=null;
            ObjectNode o=Json.object(ProtocolMessageType.ROOM_CANCELLED);
            o.put("reason",reason);
            o.put("coins",balance(h.userId));
            h.send(o);
        }
        room.players.clear();
        RoomRegistry.all().remove(room.id);
        RoomService.broadcastLobby();

        }
    }
    public static void leaveWaiting(Room room, ClientHandler leaver) {
        synchronized (room) {
        if(room.started){
            leaveByChoice(room, leaver);
            return;
        }
        int leavingIndex=room.index(leaver);
        if(leavingIndex<0)return;
        GameService.cancelPurchaseTimeout(room);
        GameService.refundPurchases(room);
        room.players.remove(leaver);
        leaver.room=null;
        TerminalLog.log("ROOM", "Player left room=" + room.id + " username=" + leaver.username);
        ObjectNode left=Json.object(ProtocolMessageType.ROOM_LEFT);
        left.put("reason","Bạn đã rời phòng chờ.");
        left.put("coins",balance(leaver.userId));
        leaver.send(left);
        if(room.players.isEmpty()){
            RoomRegistry.all().remove(room.id);
            room.cancelled=true;
        } else {
            // Keep the room alive for the remaining player; reset all pre-game choices.
            room.ready[0]=room.ready[1]=false;
            room.rpsPhaseStarted=false;
            room.rps[0]=room.rps[1]=null;
            room.pendingRpsWinner=-1;
            room.selected[0].clear();
            room.selected[1].clear();
            room.owned[0].clear();
            room.owned[1].clear();
            room.coinsChange[0]=room.coinsChange[1]=0;
            room.rankChange[0]=room.rankChange[1]=0;
            room.buyConfirmed0=room.buyConfirmed1=false;
            room.offers[0].clear();
            room.offers[1].clear();
            room.broadcastLobbyState();
        }
        RoomService.broadcastLobby();

        }
    }
    public static void playerDisconnected(Room room, ClientHandler h) {
        synchronized (room) {
        if(room.finished||room.cancelled)return;
        TerminalLog.log("ROOM", "Player disconnected from room=" + room.id + " username=" + h.username);
        if(room.started){
            room.cancelMatch(h,"Mất kết nối trong trận.");
        } else {
            leaveWaiting(room, h);
        }

        }
    }
    public static void leaveByChoice(Room room, ClientHandler h) {
        synchronized (room) {
        if(room.finished||room.cancelled)return;
        if(room.started){
            TerminalLog.log("GAME", "Player left active match room=" + room.id + " username=" + h.username);
            room.cancelMatch(h,"Người chơi đã thoát trận.");
        } else{
            GameService.refundPurchases(room);
            cancelWaiting(room, "Người chơi đã rời phòng trước khi trận bắt đầu.");
        }

        }
    }
}
