package com.chatapp.search;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.ElasticsearchException;
import co.elastic.clients.elasticsearch._types.mapping.Property;
import jakarta.annotation.PostConstruct;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class SearchIndexInitializer {

	public static final String INDEX_NAME = "chat_messages";

	private final ElasticsearchClient elasticsearchClient;

	@PostConstruct
	void initialize() {
		ensureIndexExists();
	}

	public boolean ensureIndexExists() {
		try {
			boolean exists = elasticsearchClient.indices()
					.exists(request -> request.index(INDEX_NAME))
					.value();
			if (exists) {
				return true;
			}
			elasticsearchClient.indices().create(request -> request
					.index(INDEX_NAME)
					.mappings(mapping -> mapping
							.properties("messageId", Property.of(property -> property.keyword(keyword -> keyword)))
							.properties("conversationId", Property.of(property -> property.keyword(keyword -> keyword)))
							.properties("senderId", Property.of(property -> property.keyword(keyword -> keyword)))
							.properties("content", Property.of(property -> property.text(text -> text.analyzer("standard"))))
							.properties("createdAt", Property.of(property -> property.date(date -> date)))
							.properties("expiresAt", Property.of(property -> property.date(date -> date)))));
			log.info("Created Elasticsearch index {}", INDEX_NAME);
			return true;
		}
		catch (ElasticsearchException | IOException ex) {
			log.warn("Elasticsearch is unavailable; search index {} will be created when Elasticsearch is available", INDEX_NAME, ex);
			return false;
		}
	}
}
