package com.chatapp.cleanup;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.ElasticsearchException;
import com.chatapp.search.SearchIndexInitializer;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class ElasticsearchTtlCleanupJob {

	private final ElasticsearchClient elasticsearchClient;
	private final SearchIndexInitializer searchIndexInitializer;

	@Scheduled(cron = "0 30 2 * * *")
	public void deleteExpiredSearchDocuments() {
		Instant startedAt = Instant.now();
		if (!searchIndexInitializer.ensureIndexExists()) {
			log.warn("Expired Elasticsearch document cleanup skipped because Elasticsearch is unavailable");
			return;
		}
		try {
			var response = elasticsearchClient.deleteByQuery(request -> request
					.index(SearchIndexInitializer.INDEX_NAME)
					.query(query -> query.range(range -> range.date(date -> date
							.field("expiresAt")
							.lt(startedAt.toString())))));
			long deleted = response.deleted() == null ? 0 : response.deleted();
			log.info(
					"Expired Elasticsearch document cleanup finished: deleted={} durationMs={}",
					deleted,
					Duration.between(startedAt, Instant.now()).toMillis());
		}
		catch (ElasticsearchException | IOException ex) {
			log.warn("Expired Elasticsearch document cleanup failed", ex);
		}
	}
}
