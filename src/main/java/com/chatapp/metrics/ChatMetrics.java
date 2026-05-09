package com.chatapp.metrics;

import com.chatapp.auth.DeviceType;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ChatMetrics {

	private final MeterRegistry meterRegistry;
	private final Map<DeviceType, AtomicInteger> activeWebSocketSessions = new EnumMap<>(DeviceType.class);

	public void registerActiveWebSocketGauge(DeviceType deviceType) {
		activeWebSocketSessions.computeIfAbsent(deviceType, key -> {
			AtomicInteger value = new AtomicInteger();
			Gauge.builder("chat_ws_active_sessions", value, AtomicInteger::get)
					.description("Active WebSocket sessions on this server node")
					.tag("deviceType", key.name())
					.register(meterRegistry);
			return value;
		});
	}

	public void websocketSessionRegistered(DeviceType deviceType) {
		registerActiveWebSocketGauge(deviceType);
		activeWebSocketSessions.get(deviceType).incrementAndGet();
		Counter.builder("chat_ws_sessions_registered_total")
				.tag("deviceType", deviceType.name())
				.register(meterRegistry)
				.increment();
	}

	public int activeWebSocketSessions() {
		return activeWebSocketSessions.values().stream()
				.mapToInt(AtomicInteger::get)
				.sum();
	}

	public void websocketSessionUnregistered(DeviceType deviceType) {
		registerActiveWebSocketGauge(deviceType);
		activeWebSocketSessions.get(deviceType).updateAndGet(current -> Math.max(0, current - 1));
		Counter.builder("chat_ws_sessions_unregistered_total")
				.tag("deviceType", deviceType.name())
				.register(meterRegistry)
				.increment();
	}

	public void forceLogout(DeviceType deviceType) {
		Counter.builder("chat_ws_force_logout_total")
				.tag("deviceType", deviceType.name())
				.register(meterRegistry)
				.increment();
	}

	public void messagePublished(String type) {
		Counter.builder("chat_messages_published_total")
				.tag("type", type)
				.register(meterRegistry)
				.increment();
	}

	public void messageFanout(int recipients, long onlineSessions, Instant createdAt) {
		Counter.builder("chat_messages_fanout_total")
				.register(meterRegistry)
				.increment();
		meterRegistry.summary("chat_messages_fanout_recipients").record(recipients);
		meterRegistry.summary("chat_messages_fanout_online_sessions").record(onlineSessions);
		recordSince("chat_message_delivery_latency", createdAt);
	}

	public void searchIndexed(Instant createdAt) {
		Counter.builder("chat_search_indexed_total")
				.register(meterRegistry)
				.increment();
		recordSince("chat_search_index_lag", createdAt);
	}

	public void searchDeleted() {
		Counter.builder("chat_search_deleted_total")
				.register(meterRegistry)
				.increment();
	}

	public Timer.Sample startTimer() {
		return Timer.start(meterRegistry);
	}

	public void stopSearchTimer(Timer.Sample sample, boolean success) {
		sample.stop(Timer.builder("chat_search_request_duration")
				.tag("status", success ? "success" : "error")
				.register(meterRegistry));
	}

	private void recordSince(String metricName, Instant startedAt) {
		if (startedAt == null) {
			return;
		}
		long millis = Math.max(0, Duration.between(startedAt, Instant.now()).toMillis());
		Timer.builder(metricName)
				.register(meterRegistry)
				.record(millis, TimeUnit.MILLISECONDS);
	}
}
