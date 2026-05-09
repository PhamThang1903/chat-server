package com.chatapp.websocket;

import com.chatapp.auth.DeviceType;
import java.util.UUID;

public record DeviceSession(UUID userId, DeviceType deviceType, String nodeId, String socketId) {
}
