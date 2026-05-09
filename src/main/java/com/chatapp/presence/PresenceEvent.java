package com.chatapp.presence;

import java.time.Instant;
import java.util.UUID;

public record PresenceEvent(
		UUID userId,
		PresenceStatus status,
		Instant occurredAt) {
}
