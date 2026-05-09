package com.chatapp.delivery;

import com.chatapp.message.Message;
import com.chatapp.message.MessageStatus;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DeliveryStatusService {

	private final MessageDeliveryRepository deliveryRepository;

	public DeliveryStatusSummary summarize(UUID messageId) {
		long recipientCount = deliveryRepository.countRecipients(messageId);
		long deliveredCount = deliveryRepository.countRecipientsWithStatusIn(
				messageId,
				List.of(MessageStatus.DELIVERED, MessageStatus.READ));
		long readCount = deliveryRepository.countRecipientsWithStatusIn(messageId, List.of(MessageStatus.READ));
		MessageStatus aggregateStatus = aggregateStatus(recipientCount, deliveredCount, readCount);
		return new DeliveryStatusSummary(aggregateStatus, recipientCount, deliveredCount, readCount);
	}

	public DeliveryStatusSummary refreshAggregate(Message message) {
		DeliveryStatusSummary summary = summarize(message.getId());
		message.setStatus(summary.status());
		return summary;
	}

	private MessageStatus aggregateStatus(long recipientCount, long deliveredCount, long readCount) {
		if (recipientCount > 0 && readCount == recipientCount) {
			return MessageStatus.READ;
		}
		if (recipientCount > 0 && deliveredCount == recipientCount) {
			return MessageStatus.DELIVERED;
		}
		return MessageStatus.SENT;
	}
}
