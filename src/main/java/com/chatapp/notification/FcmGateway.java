package com.chatapp.notification;

public interface FcmGateway {

	FcmSendResult send(FcmDevice device, NotificationEvent event);
}
