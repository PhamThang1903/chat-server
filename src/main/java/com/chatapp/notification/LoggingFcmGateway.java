package com.chatapp.notification;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class LoggingFcmGateway implements FcmGateway {

	@Override
	public FcmSendResult send(FcmDevice device, NotificationEvent event) {
		log.info("FCM push placeholder: deviceType={}, userId={}, conversationId={}, messageId={}",
				device.deviceType(), event.userId(), event.conversationId(), event.messageId());
		return FcmSendResult.success("local-placeholder");
	}
}
