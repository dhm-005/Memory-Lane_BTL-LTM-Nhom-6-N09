package com.cardgame.client.network;

public final class ProtocolMessageType {
    public static final String REGISTER = "REGISTER";
    public static final String LOGIN = "LOGIN";
    public static final String CHANGE_PASSWORD = "CHANGE_PASSWORD";
    public static final String LIST_ROOMS = "LIST_ROOMS";
    public static final String CREATE_ROOM = "CREATE_ROOM";
    public static final String JOIN_ROOM = "JOIN_ROOM";
    public static final String READY = "READY";
    public static final String UNREADY = "UNREADY";
    public static final String LEAVE_ROOM = "LEAVE_ROOM";
    public static final String RPS_CHOICE = "RPS_CHOICE";
    public static final String CHOOSE_ORDER = "CHOOSE_ORDER";
    public static final String BUY_SELECTION = "BUY_SELECTION";
    public static final String BUY_CONFIRM = "BUY_CONFIRM";
    public static final String FLIP = "FLIP";
    public static final String USE_CARD = "USE_CARD";
    public static final String SKIP_CARD = "SKIP_CARD";
    public static final String SHIELD_RESPONSE = "SHIELD_RESPONSE";
    public static final String LEAVE_MATCH = "LEAVE_MATCH";
    public static final String SOLO_START = "SOLO_START";
    public static final String SOLO_BEST = "SOLO_BEST";
    public static final String SOLO_LEVEL_COMPLETE = "SOLO_LEVEL_COMPLETE";
    public static final String HISTORY = "HISTORY";
    public static final String LEADERBOARD = "LEADERBOARD";
    public static final String SOLO_LEADERBOARD = "SOLO_LEADERBOARD";
    public static final String CARD_COLLECTION = "CARD_COLLECTION";
    public static final String LOGOUT = "LOGOUT";

    public static final String ERROR = "ERROR";
    public static final String SESSION_REPLACED = "SESSION_REPLACED";
    public static final String LOGIN_FAILED = "LOGIN_FAILED";
    public static final String LOGIN_OK = "LOGIN_OK";
    public static final String PASSWORD_CHANGED = "PASSWORD_CHANGED";
    public static final String LOGOUT_OK = "LOGOUT_OK";
    public static final String ROOMS = "ROOMS";
    public static final String LOBBY_UPDATE = "LOBBY_UPDATE";
    public static final String ROOM_JOINED = "ROOM_JOINED";
    public static final String ROOM_CANCELLED = "ROOM_CANCELLED";
    public static final String ROOM_LEFT = "ROOM_LEFT";
    public static final String ROOM_STATE = "ROOM_STATE";
    public static final String RPS_START = "RPS_START";
    public static final String RPS_WAIT = "RPS_WAIT";
    public static final String RPS_TIE = "RPS_TIE";
    public static final String RPS_RESULT = "RPS_RESULT";
    public static final String ORDER_SELECTED = "ORDER_SELECTED";
    public static final String CARD_OFFERS = "CARD_OFFERS";
    public static final String BUY_CONFIRMED = "BUY_CONFIRMED";
    public static final String COINS_UPDATED = "COINS_UPDATED";
    public static final String GAME_START = "GAME_START";
    public static final String PRIVATE_CARDS = "PRIVATE_CARDS";
    public static final String CARD_FLIP = "CARD_FLIP";
    public static final String ROUND_RESULT = "ROUND_RESULT";
    public static final String BOARD_RESET = "BOARD_RESET";
    public static final String TURN_CHANGED = "TURN_CHANGED";
    public static final String CARD_PROMPT = "CARD_PROMPT";
    public static final String CARD_USED = "CARD_USED";
    public static final String CARD_EFFECT = "CARD_EFFECT";
    public static final String SHIELD_PROMPT = "SHIELD_PROMPT";
    public static final String SHIELD_BLOCKED = "SHIELD_BLOCKED";
    public static final String PRIVATE_REVEAL = "PRIVATE_REVEAL";
    public static final String CARD_FAILED = "CARD_FAILED";
    public static final String BONUS_ATTEMPT = "BONUS_ATTEMPT";
    public static final String LUCKY_PAIR = "LUCKY_PAIR";
    public static final String BOARD_SHUFFLED = "BOARD_SHUFFLED";
    public static final String TURN_SKIPPED = "TURN_SKIPPED";
    public static final String TURN_TIMEOUT = "TURN_TIMEOUT";
    public static final String GAME_OVER = "GAME_OVER";
    public static final String MATCH_CANCELLED = "MATCH_CANCELLED";
    public static final String SOLO_LEVEL_OK = "SOLO_LEVEL_OK";
    public static final String SOLO_REWARD_OK = "SOLO_REWARD_OK";

    private ProtocolMessageType() {
    }
}
