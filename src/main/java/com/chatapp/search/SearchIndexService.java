package com.chatapp.search;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.ElasticsearchException;
import com.chatapp.metrics.ChatMetrics;
import java.io.IOException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SearchIndexService {

	private final ElasticsearchClient elasticsearchClient;
	private final SearchIndexInitializer searchIndexInitializer;
	private final ChatMetrics chatMetrics;

	public void index(SearchIndexEvent event) {
		if (!searchIndexInitializer.ensureIndexExists()) {
			throw new SearchUnavailableException("Elasticsearch is unavailable", null);
		}
		try {
			elasticsearchClient.index(request -> request
					.index(SearchIndexInitializer.INDEX_NAME)
					.id(event.messageId().toString())
					.document(new MessageSearchDocument(event)));
			chatMetrics.searchIndexed(event.createdAt());
		}
		catch (ElasticsearchException | IOException ex) {
			throw new SearchUnavailableException("Elasticsearch is unavailable", ex);
		}
	}

	public void delete(UUID messageId) {
		try {
			elasticsearchClient.delete(request -> request
					.index(SearchIndexInitializer.INDEX_NAME)
					.id(messageId.toString()));
			chatMetrics.searchDeleted();
		}
		catch (ElasticsearchException | IOException ex) {
			throw new SearchUnavailableException("Elasticsearch is unavailable", ex);
		}
	}
}
