package com.chatapp.admin;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.chatapp.auth.JwtAuthenticationFilter;
import com.chatapp.auth.JwtService;
import com.chatapp.auth.RestAuthenticationEntryPoint;
import com.chatapp.auth.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AdminUiController.class)
@Import({ SecurityConfig.class, JwtAuthenticationFilter.class, RestAuthenticationEntryPoint.class })
class AdminUiControllerTests {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private JwtService jwtService;

	@Test
	void servesAdminUiWithoutAuthentication() throws Exception {
		mockMvc.perform(get("/admin-ui/"))
				.andExpect(status().isOk())
				.andExpect(forwardedUrl("/admin-ui/index.html"));
	}
}
