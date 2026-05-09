package com.chatapp.common.health;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import io.minio.MinioClient;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class InfrastructureHealthIndicator implements HealthIndicator {

	private final JdbcTemplate jdbcTemplate;
	private final RedisConnectionFactory redisConnectionFactory;
	private final KafkaProperties kafkaProperties;
	private final ElasticsearchClient elasticsearchClient;
	private final MinioClient minioClient;

	@Override
	public Health health() {
		Map<String, Object> details = new LinkedHashMap<>();
		boolean up = true;

		up &= check(details, "postgresql", () -> jdbcTemplate.queryForObject("select 1", Integer.class));
		up &= check(details, "redis", () -> {
			try (RedisConnection connection = redisConnectionFactory.getConnection()) {
				connection.ping();
			}
		});
		up &= check(details, "kafka", this::checkKafka);
		up &= check(details, "elasticsearch", elasticsearchClient::info);
		up &= check(details, "minio", minioClient::listBuckets);

		Health.Builder builder = up ? Health.up() : Health.down();
		return builder.withDetails(details).build();
	}

	private void checkKafka() throws Exception {
		Map<String, Object> config = new HashMap<>();
		config.put(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, String.join(",", kafkaProperties.getBootstrapServers()));
		try (AdminClient adminClient = AdminClient.create(config)) {
			adminClient.describeCluster().nodes().get(5, TimeUnit.SECONDS);
		}
	}

	private boolean check(Map<String, Object> details, String name, CheckedOperation operation) {
		try {
			operation.run();
			details.put(name, "UP");
			return true;
		}
		catch (Exception ex) {
			details.put(name, "DOWN: " + ex.getClass().getSimpleName());
			return false;
		}
	}

	@FunctionalInterface
	private interface CheckedOperation {
		void run() throws Exception;
	}
}
