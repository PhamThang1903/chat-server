package com.chatapp.cleanup;

import com.chatapp.message.MessageRepository;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@EnableConfigurationProperties(CleanupProperties.class)
@Slf4j
public class MessageTtlCleanupJob {

	private final MessageRepository messageRepository;
	private final CleanupProperties cleanupProperties;

	@Scheduled(cron = "0 0 2 * * *")
	@Transactional
	public void deleteExpiredMessages() {
		Instant startedAt = Instant.now();
		int deletedTotal = 0;
		int deleted;
		do {
			deleted = messageRepository.deleteExpiredBatch(startedAt, cleanupProperties.messageBatchSize());
			deletedTotal += deleted;
		}
		while (deleted == cleanupProperties.messageBatchSize());
		log.info(
				"Expired PostgreSQL message cleanup finished: deleted={} durationMs={}",
				deletedTotal,
				Duration.between(startedAt, Instant.now()).toMillis());
	}
}
