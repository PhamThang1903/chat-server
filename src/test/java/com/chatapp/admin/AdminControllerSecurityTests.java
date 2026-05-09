package com.chatapp.admin;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.chatapp.auth.ChatPrincipal;
import com.chatapp.auth.DeviceType;
import com.chatapp.auth.JwtAuthenticationFilter;
import com.chatapp.auth.JwtService;
import com.chatapp.auth.RestAuthenticationEntryPoint;
import com.chatapp.auth.SecurityConfig;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AdminController.class)
@Import({ SecurityConfig.class, JwtAuthenticationFilter.class, RestAuthenticationEntryPoint.class })
class AdminControllerSecurityTests {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private JwtService jwtService;

	@MockitoBean
	private AdminUserService adminUserService;

	@MockitoBean
	private AdminMetricsService adminMetricsService;

	@Test
	void rejectsUnauthenticatedAdminRequest() throws Exception {
		mockMvc.perform(get("/api/v1/admin/metrics"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.error").value("unauthorized"));
	}

	@Test
	void rejectsNonAdminJwt() throws Exception {
		when(jwtService.parseAccessToken("user-token"))
				.thenReturn(new ChatPrincipal(UUID.randomUUID(), DeviceType.WEB, List.of("ROLE_USER")));

		mockMvc.perform(get("/api/v1/admin/metrics")
						.header("Authorization", "Bearer user-token"))
				.andExpect(status().isForbidden());
	}

	@Test
	void allowsAdminJwt() throws Exception {
		when(jwtService.parseAccessToken("admin-token"))
				.thenReturn(new ChatPrincipal(UUID.randomUUID(), DeviceType.WEB, List.of("ROLE_ADMIN")));
		when(adminMetricsService.metrics())
				.thenReturn(new AdminMetricsResponse(1, 2, 2, 0, 3, 0, 4.5, 1, 0.0, "1m"));

		mockMvc.perform(get("/api/v1/admin/metrics")
						.header("Authorization", "Bearer admin-token"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.activeConnections").value(1))
				.andExpect(jsonPath("$.totalUsers").value(2));
	}
}
