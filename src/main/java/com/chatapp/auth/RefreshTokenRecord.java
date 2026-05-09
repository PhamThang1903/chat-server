package com.chatapp.auth;

import java.util.UUID;

public record RefreshTokenRecord(UUID userId, DeviceType deviceType, String token) {
}
