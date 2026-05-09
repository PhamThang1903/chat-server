package com.chatapp.admin;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

class AdminDashboardStaticTests {

	@Test
	void adminDashboardStaticResourcesArePackaged() throws Exception {
		ClassPathResource index = new ClassPathResource("static/admin-ui/index.html");
		ClassPathResource dashboard = new ClassPathResource("static/admin-ui/admin-dashboard.jsx");

		assertThat(index.exists()).isTrue();
		assertThat(dashboard.exists()).isTrue();

		String indexHtml = index.getContentAsString(StandardCharsets.UTF_8);
		String dashboardJsx = dashboard.getContentAsString(StandardCharsets.UTF_8);

		assertThat(indexHtml).contains("admin-dashboard.jsx");
		assertThat(dashboardJsx)
				.contains("Demo Mode")
				.contains("const API_BASE = \"/api/v1\"")
				.contains("/auth/login")
				.contains("/admin/users")
				.contains("/admin/metrics")
				.contains("/admin/logs/stream")
				.contains("DB Schema")
				.contains("Architecture");
	}
}
