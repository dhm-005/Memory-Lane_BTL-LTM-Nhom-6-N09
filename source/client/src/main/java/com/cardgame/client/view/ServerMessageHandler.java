package com.cardgame.client.view;

import com.cardgame.client.network.ProtocolMessageType;
import tools.jackson.databind.node.ObjectNode;
import com.cardgame.client.controller.LoginResponseHandler;
import com.cardgame.client.controller.RoomResponseHandler;
import com.cardgame.client.controller.GameResponseHandler;
import com.cardgame.client.controller.DataResponseHandler;
import com.cardgame.client.util.Json;

final class ServerMessageHandler {
    private ServerMessageHandler() {}

    static void handle(MainFrame owner, ObjectNode message) {
        ObjectNode m = message;
        String type = Json.str(message, "type");
        switch (type) {
            case ProtocolMessageType.ERROR -> LoginResponseHandler.handle(owner, m);
            case ProtocolMessageType.LOGIN_FAILED -> LoginResponseHandler.handle(owner, m);
            case ProtocolMessageType.LOGIN_OK -> LoginResponseHandler.handle(owner, m);
            case ProtocolMessageType.LOGOUT_OK -> LoginResponseHandler.handle(owner, m);
            case ProtocolMessageType.PASSWORD_CHANGED -> LoginResponseHandler.handle(owner, m);
            case ProtocolMessageType.SESSION_REPLACED -> LoginResponseHandler.handle(owner, m);
            case ProtocolMessageType.LOBBY_UPDATE -> RoomResponseHandler.handle(owner, m);
            case ProtocolMessageType.ROOMS -> RoomResponseHandler.handle(owner, m);
            case ProtocolMessageType.ROOM_CANCELLED -> RoomResponseHandler.handle(owner, m);
            case ProtocolMessageType.ROOM_JOINED -> RoomResponseHandler.handle(owner, m);
            case ProtocolMessageType.ROOM_LEFT -> RoomResponseHandler.handle(owner, m);
            case ProtocolMessageType.ROOM_STATE -> RoomResponseHandler.handle(owner, m);
            case ProtocolMessageType.BOARD_RESET -> GameResponseHandler.handle(owner, m);
            case ProtocolMessageType.BOARD_SHUFFLED -> GameResponseHandler.handle(owner, m);
            case ProtocolMessageType.BONUS_ATTEMPT -> GameResponseHandler.handle(owner, m);
            case ProtocolMessageType.BUY_CONFIRMED -> GameResponseHandler.handle(owner, m);
            case ProtocolMessageType.CARD_EFFECT -> GameResponseHandler.handle(owner, m);
            case ProtocolMessageType.CARD_FAILED -> GameResponseHandler.handle(owner, m);
            case ProtocolMessageType.CARD_FLIP -> GameResponseHandler.handle(owner, m);
            case ProtocolMessageType.CARD_OFFERS -> GameResponseHandler.handle(owner, m);
            case ProtocolMessageType.CARD_PROMPT -> GameResponseHandler.handle(owner, m);
            case ProtocolMessageType.CARD_USED -> GameResponseHandler.handle(owner, m);
            case ProtocolMessageType.COINS_UPDATED -> GameResponseHandler.handle(owner, m);
            case ProtocolMessageType.GAME_OVER -> GameResponseHandler.handle(owner, m);
            case ProtocolMessageType.GAME_START -> GameResponseHandler.handle(owner, m);
            case ProtocolMessageType.LUCKY_PAIR -> GameResponseHandler.handle(owner, m);
            case ProtocolMessageType.MATCH_CANCELLED -> GameResponseHandler.handle(owner, m);
            case ProtocolMessageType.ORDER_SELECTED -> GameResponseHandler.handle(owner, m);
            case ProtocolMessageType.PRIVATE_CARDS -> GameResponseHandler.handle(owner, m);
            case ProtocolMessageType.PRIVATE_REVEAL -> GameResponseHandler.handle(owner, m);
            case ProtocolMessageType.ROUND_RESULT -> GameResponseHandler.handle(owner, m);
            case ProtocolMessageType.RPS_RESULT -> GameResponseHandler.handle(owner, m);
            case ProtocolMessageType.RPS_START -> GameResponseHandler.handle(owner, m);
            case ProtocolMessageType.RPS_TIE -> GameResponseHandler.handle(owner, m);
            case ProtocolMessageType.RPS_WAIT -> GameResponseHandler.handle(owner, m);
            case ProtocolMessageType.SHIELD_BLOCKED -> GameResponseHandler.handle(owner, m);
            case ProtocolMessageType.SHIELD_PROMPT -> GameResponseHandler.handle(owner, m);
            case ProtocolMessageType.SOLO_BEST -> GameResponseHandler.handle(owner, m);
            case ProtocolMessageType.SOLO_LEVEL_OK -> GameResponseHandler.handle(owner, m);
            case ProtocolMessageType.SOLO_REWARD_OK -> GameResponseHandler.handle(owner, m);
            case ProtocolMessageType.TURN_CHANGED -> GameResponseHandler.handle(owner, m);
            case ProtocolMessageType.TURN_SKIPPED -> GameResponseHandler.handle(owner, m);
            case ProtocolMessageType.TURN_TIMEOUT -> GameResponseHandler.handle(owner, m);
            case ProtocolMessageType.CARD_COLLECTION -> DataResponseHandler.handle(owner, m);
            case ProtocolMessageType.HISTORY -> DataResponseHandler.handle(owner, m);
            case ProtocolMessageType.LEADERBOARD -> DataResponseHandler.handle(owner, m);
            case ProtocolMessageType.SOLO_LEADERBOARD -> DataResponseHandler.handle(owner, m);
            default -> { }
        }
    }
}
