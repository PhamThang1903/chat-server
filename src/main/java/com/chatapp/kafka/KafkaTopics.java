package com.chatapp.kafka;

public final class KafkaTopics {

	public static final String CHAT_MESSAGES = "chat.messages";
	public static final String CHAT_DELIVERY_STATUS = "chat.delivery-status";
	public static final String CHAT_NOTIFICATIONS = "chat.notifications";
	public static final String CHAT_PRESENCE = "chat.presence";
	public static final String CHAT_SEARCH_INDEX = "chat.search-index";
	public static final String CHAT_TYPING = "chat.typing";

	private KafkaTopics() {
	}
}
