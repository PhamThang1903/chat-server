package com.chatapp.cleanup;

import com.chatapp.user.UserRepository;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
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
public class UserCleanupJob {

	private final UserRepository userRepository;
	private final CleanupProperties cleanupProperties;

	@Scheduled(cron = "0 0 3 * * MON")
	@Transactional
	public void hardDeleteOldSoftDeletedUsers() {
		Instant startedAt = Instant.now();
		Instant cutoff = startedAt.minus(cleanupProperties.softDeletedUserRetentionDays(), ChronoUnit.DAYS);
		int deletedTotal = 0;
		List<UUID> userIds;
		do {
			userIds = userRepository.findSoftDeletedIdsBefore(cutoff, cleanupProperties.userBatchSize());
			if (userIds.isEmpty()) {
				break;
			}
			int deliveryRows = userRepository.deleteDeliveryRowsForUsers(userIds);
			int membershipRows = userRepository.deleteMembershipRowsForUsers(userIds);
			int messageRows = userRepository.nullMessageSenderForUsers(userIds);
			int conversationRows = userRepository.nullConversationCreatorForUsers(userIds);
			int deletedUsers = userRepository.hardDeleteUsers(userIds);
			deletedTotal += deletedUsers;
			log.info(
					"Soft-deleted user cleanup batch: users={} deliveryRows={} membershipRows={} messagesAnonymized={} conversationsAnonymized={}",
					deletedUsers,
					deliveryRows,
					membershipRows,
					messageRows,
					conversationRows);
		}
		while (userIds.size() == cleanupProperties.userBatchSize());
		log.info(
				"Soft-deleted user cleanup finished: deleted={} cutoff={} durationMs={}",
				deletedTotal,
				cutoff,
				Duration.between(startedAt, Instant.now()).toMillis());
	}
}
