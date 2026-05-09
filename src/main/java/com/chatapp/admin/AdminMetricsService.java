package com.chatapp.admin;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import com.chatapp.message.MessageRepository;
import com.chatapp.metrics.ChatMetrics;
import com.chatapp.upload.MinioProperties;
import com.chatapp.user.UserRepository;
import io.minio.ListObjectsArgs;
import io.minio.MinioClient;
import io.minio.Result;
import io.minio.messages.Item;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.common.TopicPartition;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminMetricsService {

	private static final double BYTES_PER_MEGABYTE = 1024.0 * 1024.0;
	private static final double BYTES_PER_GIGABYTE = 1024.0 * 1024.0 * 1024.0;

	private final ChatMetrics chatMetrics;
	private final UserRepository userRepository;
	private final MessageRepository messageRepository;
	private final RedisConnectionFactory redisConnectionFactory;
	private final KafkaProperties kafkaProperties;
	private final ElasticsearchClient elasticsearchClient;
	private final MinioClient minioClient;
	private final MinioProperties minioProperties;
	private final Instant startedAt = Instant.now();

	public AdminMetricsResponse metrics() {
		return new AdminMetricsResponse(
				chatMetrics.activeWebSocketSessions(),
				userRepository.count(),
				userRepository.countByDeletedAtIsNull(),
				userRepository.countByDeletedAtIsNotNull(),
				messageRepository.countByCreatedAtGreaterThanEqualAndDeletedAtIsNull(Instant.now().minus(Duration.ofHours(24))),
				kafkaLag(),
				redisMemoryMb(),
				esPrimaryShards(),
				storageUsedGb(),
				uptime());
	}

	private long kafkaLag() {
		Map<String, Object> config = new HashMap<>();
		config.put(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, String.join(",", kafkaProperties.getBootstrapServers()));
		try (AdminClient adminClient = AdminClient.create(config)) {
			String groupId = kafkaProperties.getConsumer().getGroupId();
			Map<TopicPartition, OffsetAndMetadata> groupOffsets = adminClient
					.listConsumerGroupOffsets(groupId)
					.partitionsToOffsetAndMetadata()
					.get(5, TimeUnit.SECONDS);
			if (groupOffsets.isEmpty()) {
				return 0;
			}
			Map<TopicPartition, Long> endOffsets = adminClient
					.listOffsets(groupOffsets.keySet().stream()
							.collect(java.util.stream.Collectors.toMap(
									partition -> partition,
									partition -> org.apache.kafka.clients.admin.OffsetSpec.latest())))
					.all()
					.get(5, TimeUnit.SECONDS)
					.entrySet()
					.stream()
					.collect(java.util.stream.Collectors.toMap(Map.Entry::getKey, entry -> entry.getValue().offset()));
			return groupOffsets.entrySet().stream()
					.mapToLong(entry -> Math.max(0, endOffsets.getOrDefault(entry.getKey(), entry.getValue().offset()) - entry.getValue().offset()))
					.sum();
		}
		catch (Exception ex) {
			log.debug("Unable to calculate Kafka lag for admin metrics", ex);
			return 0;
		}
	}

	private double redisMemoryMb() {
		try (RedisConnection connection = redisConnectionFactory.getConnection()) {
			Properties memory = connection.serverCommands().info("memory");
			String usedMemory = memory == null ? null : memory.getProperty("used_memory");
			if (usedMemory == null) {
				return 0;
			}
			return Math.round((Long.parseLong(usedMemory) / BYTES_PER_MEGABYTE) * 10.0) / 10.0;
		}
		catch (Exception ex) {
			log.debug("Unable to read Redis memory for admin metrics", ex);
			return 0;
		}
	}

	private int esPrimaryShards() {
		try {
			Integer shards = elasticsearchClient.cluster().health().activePrimaryShards();
			return shards == null ? 0 : shards;
		}
		catch (Exception ex) {
			log.debug("Unable to read Elasticsearch shard count for admin metrics", ex);
			return 0;
		}
	}

	private double storageUsedGb() {
		try {
			long bytes = 0;
			Iterable<Result<Item>> results = minioClient.listObjects(ListObjectsArgs.builder()
					.bucket(minioProperties.bucket())
					.recursive(true)
					.build());
			for (Result<Item> result : results) {
				bytes += result.get().size();
			}
			return Math.round((bytes / BYTES_PER_GIGABYTE) * 10.0) / 10.0;
		}
		catch (Exception ex) {
			log.debug("Unable to read MinIO storage usage for admin metrics", ex);
			return 0;
		}
	}

	private String uptime() {
		Duration duration = Duration.between(startedAt, Instant.now());
		long days = duration.toDays();
		long hours = duration.minusDays(days).toHours();
		long minutes = duration.minusDays(days).minusHours(hours).toMinutes();
		if (days > 0) {
			return days + "d " + hours + "h " + minutes + "m";
		}
		if (hours > 0) {
			return hours + "h " + minutes + "m";
		}
		return Math.max(0, minutes) + "m";
	}
}
