package com.chatapp.search;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.ElasticsearchException;
import co.elastic.clients.elasticsearch._types.FieldValue;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import com.chatapp.common.BadRequestException;
import com.chatapp.conversation.Conversation;
import com.chatapp.conversation.ConversationMemberRepository;
import com.chatapp.conversation.ConversationRepository;
import com.chatapp.metrics.ChatMetrics;
import com.chatapp.user.ChatUser;
import com.chatapp.user.UserRepository;
import io.micrometer.core.instrument.Timer;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MessageSearchService {

	private static final int MAX_PAGE_SIZE = 50;

	private final ElasticsearchClient elasticsearchClient;
	private final ConversationMemberRepository memberRepository;
	private final ConversationRepository conversationRepository;
	private final UserRepository userRepository;
	private final ChatMetrics chatMetrics;

	@Transactional(readOnly = true)
	public SearchMessagesResponse search(UUID currentUserId, String q, UUID conversationId, UUID from, int page, int size) {
		if (q == null || q.isBlank()) {
			throw new BadRequestException("Search query must not be blank");
		}
		int pageNumber = Math.max(page, 0);
		int pageSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
		List<UUID> allowedConversationIds = allowedConversationIds(currentUserId, conversationId);
		if (allowedConversationIds.isEmpty()) {
			return new SearchMessagesResponse(0, pageNumber, pageSize, List.of());
		}

		Timer.Sample timer = chatMetrics.startTimer();
		try {
			SearchResponse<MessageSearchDocument> response = elasticsearchClient.search(request -> request
							.index(SearchIndexInitializer.INDEX_NAME)
							.from(pageNumber * pageSize)
							.size(pageSize)
							.query(query -> query.bool(bool -> {
								bool.must(must -> must.multiMatch(match -> match
										.query(q.trim())
										.fields("content")
										.fuzziness("AUTO")));
								bool.filter(filter -> filter.terms(terms -> terms
										.field("conversationId")
										.terms(values -> values.value(allowedConversationIds.stream()
												.map(UUID::toString)
												.map(FieldValue::of)
												.toList()))));
								if (from != null) {
									bool.filter(filter -> filter.term(term -> term
											.field("senderId")
											.value(from.toString())));
								}
								return bool;
							}))
							.highlight(highlight -> highlight
									.fields("content", field -> field
											.preTags("<em>")
											.postTags("</em>")
											.numberOfFragments(1)
											.fragmentSize(150))),
					MessageSearchDocument.class);
			chatMetrics.stopSearchTimer(timer, true);
			return toResponse(response, pageNumber, pageSize);
		}
		catch (ElasticsearchException | IOException ex) {
			chatMetrics.stopSearchTimer(timer, false);
			throw new SearchUnavailableException("Elasticsearch is unavailable", ex);
		}
	}

	private List<UUID> allowedConversationIds(UUID currentUserId, UUID requestedConversationId) {
		if (requestedConversationId != null) {
			if (!memberRepository.existsByConversation_IdAndUser_Id(requestedConversationId, currentUserId)) {
				return List.of();
			}
			return List.of(requestedConversationId);
		}
		return conversationRepository.findConversationsForUser(currentUserId, org.springframework.data.domain.Pageable.unpaged())
				.stream()
				.map(Conversation::getId)
				.toList();
	}

	private SearchMessagesResponse toResponse(SearchResponse<MessageSearchDocument> response, int page, int size) {
		List<MessageSearchDocument> documents = response.hits().hits().stream()
				.map(Hit::source)
				.toList();
		Map<UUID, Conversation> conversations = conversationRepository.findAllById(documents.stream()
						.map(MessageSearchDocument::getConversationId)
						.toList())
				.stream()
				.collect(Collectors.toMap(Conversation::getId, Function.identity()));
		Map<UUID, ChatUser> users = userRepository.findAllById(documents.stream()
						.map(MessageSearchDocument::getSenderId)
						.toList())
				.stream()
				.collect(Collectors.toMap(ChatUser::getId, Function.identity()));

		List<SearchMessageResult> results = response.hits().hits().stream()
				.map(hit -> toResult(hit, conversations, users))
				.toList();
		long total = response.hits().total() == null ? results.size() : response.hits().total().value();
		return new SearchMessagesResponse(total, page, size, results);
	}

	private SearchMessageResult toResult(
			Hit<MessageSearchDocument> hit,
			Map<UUID, Conversation> conversations,
			Map<UUID, ChatUser> users) {
		MessageSearchDocument document = hit.source();
		String snippet = hit.highlight().getOrDefault("content", List.of()).stream()
				.findFirst()
				.orElse(document.getContent());
		Conversation conversation = conversations.get(document.getConversationId());
		ChatUser sender = users.get(document.getSenderId());
		return new SearchMessageResult(
				document.getMessageId(),
				document.getConversationId(),
				conversation == null ? null : conversation.getName(),
				document.getSenderId(),
				sender == null ? null : senderName(sender),
				snippet,
				document.getCreatedAt());
	}

	private String senderName(ChatUser sender) {
		if (sender.getDisplayName() != null && !sender.getDisplayName().isBlank()) {
			return sender.getDisplayName();
		}
		return sender.getUsername();
	}
}
