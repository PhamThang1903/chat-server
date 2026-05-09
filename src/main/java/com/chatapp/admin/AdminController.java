package com.chatapp.admin;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminController {

	private final AdminUserService adminUserService;
	private final AdminMetricsService adminMetricsService;

	@GetMapping("/users")
	public AdminUsersResponse users(
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size,
			@RequestParam(required = false) String q) {
		return adminUserService.listUsers(page, size, q);
	}

	@GetMapping("/metrics")
	public AdminMetricsResponse metrics() {
		return adminMetricsService.metrics();
	}

	@GetMapping(path = "/logs/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
	public SseEmitter logsStream(@RequestParam(required = false) String level) throws IOException {
		SseEmitter emitter = new SseEmitter(0L);
		emitter.send(SseEmitter.event()
				.name("log")
				.data(Map.of(
						"timestamp", Instant.now().toString(),
						"level", level == null ? "INFO" : level.toUpperCase(),
						"message", "Admin log stream connected")));
		return emitter;
	}
}
