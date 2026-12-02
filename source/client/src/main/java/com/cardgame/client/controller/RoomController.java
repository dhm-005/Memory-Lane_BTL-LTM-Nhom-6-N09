package com.cardgame.client.controller;

import com.cardgame.client.network.ProtocolMessageType;
import com.cardgame.client.view.MainFrame;

public final class RoomController {
    private final MainFrame view;

    public RoomController(MainFrame view) {
        this.view = view;
    }

    public void requestRooms() {
        view.send(ProtocolMessageType.LIST_ROOMS);
    }

    public void createRoom() {
        view.send(ProtocolMessageType.CREATE_ROOM);
    }

    public void joinRoom(String roomId) {
        view.send(ProtocolMessageType.JOIN_ROOM, "roomId", roomId);
    }

    public void setReady(boolean ready) {
        view.send(ready ? ProtocolMessageType.READY : ProtocolMessageType.UNREADY);
    }

    public void leaveRoom() {
        view.send(ProtocolMessageType.LEAVE_ROOM);
    }
}
