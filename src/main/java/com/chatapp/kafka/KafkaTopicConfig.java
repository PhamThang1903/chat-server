package com.chatapp.kafka;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

	@Bean
	NewTopic chatMessagesTopic() {
		return TopicBuilder.name(KafkaTopics.CHAT_MESSAGES)
				.partitions(12)
				.replicas(1)
				.build();
	}

	@Bean
	NewTopic chatDeliveryStatusTopic() {
		return TopicBuilder.name(KafkaTopics.CHAT_DELIVERY_STATUS)
				.partitions(12)
				.replicas(1)
				.build();
	}

	@Bean
	NewTopic chatSearchIndexTopic() {
		return TopicBuilder.name(KafkaTopics.CHAT_SEARCH_INDEX)
				.partitions(12)
				.replicas(1)
				.build();
	}

	@Bean
	NewTopic chatNotificationsTopic() {
		return TopicBuilder.name(KafkaTopics.CHAT_NOTIFICATIONS)
				.partitions(12)
				.replicas(1)
				.build();
	}

	@Bean
	NewTopic chatPresenceTopic() {
		return TopicBuilder.name(KafkaTopics.CHAT_PRESENCE)
				.partitions(12)
				.replicas(1)
				.build();
	}

	@Bean
	NewTopic chatTypingTopic() {
		return TopicBuilder.name(KafkaTopics.CHAT_TYPING)
				.partitions(12)
				.replicas(1)
				.build();
	}
}
