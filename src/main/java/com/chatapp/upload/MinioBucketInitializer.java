package com.chatapp.upload;

import com.chatapp.message.MessageProperties;
import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.SetBucketLifecycleArgs;
import io.minio.messages.Expiration;
import io.minio.messages.LifecycleConfiguration;
import io.minio.messages.LifecycleRule;
import io.minio.messages.RuleFilter;
import io.minio.messages.Status;
import java.time.ZonedDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@EnableConfigurationProperties(UploadProperties.class)
@Slf4j
public class MinioBucketInitializer implements ApplicationRunner {

	private final MinioClient minioClient;
	private final MinioProperties minioProperties;
	private final MessageProperties messageProperties;

	@Override
	public void run(ApplicationArguments args) throws Exception {
		boolean exists = minioClient.bucketExists(BucketExistsArgs.builder()
				.bucket(minioProperties.bucket())
				.build());
		if (!exists) {
			minioClient.makeBucket(MakeBucketArgs.builder()
					.bucket(minioProperties.bucket())
					.build());
		}
		setLifecycle();
	}

	private void setLifecycle() {
		try {
			int ttlDays = Math.toIntExact(Math.max(1, messageProperties.ttl().toDays()));
			LifecycleRule rule = new LifecycleRule(
					Status.ENABLED,
					null,
					new Expiration((ZonedDateTime) null, ttlDays, null),
					new RuleFilter(""),
					"chat-files-ttl",
					null,
					null,
					null);
			minioClient.setBucketLifecycle(SetBucketLifecycleArgs.builder()
					.bucket(minioProperties.bucket())
					.config(new LifecycleConfiguration(List.of(rule)))
					.build());
		}
		catch (Exception ex) {
			log.warn("Unable to configure MinIO lifecycle for bucket {}", minioProperties.bucket(), ex);
		}
	}
}
