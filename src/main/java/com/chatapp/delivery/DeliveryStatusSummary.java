package com.chatapp.delivery;

import com.chatapp.message.MessageStatus;

public record DeliveryStatusSummary(
		MessageStatus status,
		long recipientCount,
		long deliveredCount,
		long readCount) {
}
