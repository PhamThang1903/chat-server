package com.chatapp.cleanup;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.cleanup")
public record CleanupProperties(
		int messageBatchSize,
		int userBatchSize,
		int softDeletedUserRetentionDays) {

	public CleanupProperties {
		if (messageBatchSize <= 0) {
			messageBatchSize = 5000;
		}
		if (userBatchSize <= 0) {
			userBatchSize = 500;
		}
		if (softDeletedUserRetentionDays <= 0) {
			softDeletedUserRetentionDays = 30;
		}
	}
}
