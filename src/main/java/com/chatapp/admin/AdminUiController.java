package com.chatapp.admin;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
class AdminUiController {

	@GetMapping({ "/admin-ui", "/admin-ui/" })
	String adminUi() {
		return "forward:/admin-ui/index.html";
	}
}
