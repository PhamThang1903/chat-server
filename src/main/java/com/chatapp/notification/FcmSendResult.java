package com.chatapp.notification;

public record FcmSendResult(boolean success, boolean unregistered, String providerMessageId) {

	public static FcmSendResult success(String providerMessageId) {
		return new FcmSendResult(true, false, providerMessageId);
	}
}
