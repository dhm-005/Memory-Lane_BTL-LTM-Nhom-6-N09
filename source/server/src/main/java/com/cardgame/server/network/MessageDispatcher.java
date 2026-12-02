package com.cardgame.server.network;


import tools.jackson.databind.node.ObjectNode;
import com.cardgame.server.MainServer;
import com.cardgame.server.service.*;
import com.cardgame.server.util.Json;
public final class MessageDispatcher {
    private MessageDispatcher() {
    }
    public static void dispatch(ClientHandler client, ObjectNode message) throws Exception {
        switch (Json.str(message,"type")) {
            case ProtocolMessageType.REGISTER -> AuthService.register(client,Json.str(message,"username"),Json.str(message,"password"));
            case ProtocolMessageType.LOGIN -> AuthService.login(client,Json.str(message,"username"),Json.str(message,"password"));
            case ProtocolMessageType.CHANGE_PASSWORD -> AuthService.changePassword(client,Json.str(message,"oldPassword"),Json.str(message,"newPassword"));
            case ProtocolMessageType.LIST_ROOMS -> RoomService.listRooms(client);
            case ProtocolMessageType.CREATE_ROOM -> RoomService.createRoom(client);
            case ProtocolMessageType.JOIN_ROOM -> RoomService.joinRoom(client,Json.str(message,"roomId"));
            case ProtocolMessageType.READY -> RoomService.setReady(client, true);
            case ProtocolMessageType.UNREADY -> RoomService.setReady(client, false);
            case ProtocolMessageType.LEAVE_ROOM -> RoomService.leave(client);
            case ProtocolMessageType.RPS_CHOICE -> GameService.rpsChoice(client,Json.str(message,"choice"));
            case ProtocolMessageType.CHOOSE_ORDER -> GameService.chooseOrder(client,Json.str(message,"order"));
            case ProtocolMessageType.BUY_SELECTION -> GameService.updateBuySelection(client,message);
            case ProtocolMessageType.BUY_CONFIRM -> GameService.confirmBuy(client);
            case ProtocolMessageType.FLIP -> GameService.flip(client,Json.integer(message,"index",-1));
            case ProtocolMessageType.USE_CARD -> GameService.useCard(client,Json.str(message,"code"),Json.integer(message,"index",-1));
            case ProtocolMessageType.SKIP_CARD -> GameService.skipCard(client);
            case ProtocolMessageType.SHIELD_RESPONSE -> GameService.shieldResponse(client,message.has("use")&&message.get("use").asBoolean());
            case ProtocolMessageType.LEAVE_MATCH -> GameService.leaveMatch(client);
            case ProtocolMessageType.SOLO_START -> SoloService.start(client);
            case ProtocolMessageType.SOLO_BEST -> SoloService.soloBest(client);
            case ProtocolMessageType.SOLO_LEVEL_COMPLETE -> SoloService.soloLevelComplete(client,Json.integer(message,"level",0),Json.integer(message,"timeMs",-1));
            case ProtocolMessageType.HISTORY -> HistoryService.history(client);
            case ProtocolMessageType.LEADERBOARD -> HistoryService.leaderboard(client);
            case ProtocolMessageType.SOLO_LEADERBOARD -> SoloService.soloLeaderboard(client);
            case ProtocolMessageType.CARD_COLLECTION -> CardService.collection(client);
            case ProtocolMessageType.LOGOUT -> AuthService.logout(client);
            default -> client.send(MainServer.error("Không hỗ trợ yêu cầu này."));
        }
    }
}
