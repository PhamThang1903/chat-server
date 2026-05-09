package com.chatapp.notification;

import com.chatapp.auth.DeviceType;

public record FcmDevice(DeviceType deviceType, String token) {
}
