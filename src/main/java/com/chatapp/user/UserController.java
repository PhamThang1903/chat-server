package com.chatapp.user;

import com.chatapp.auth.CurrentUser;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

	private final UserService userService;

	@GetMapping("/me")
	public UserResponse me() {
		return userService.getProfile(CurrentUser.principal().userId());
	}

	@PutMapping("/me")
	public UserResponse updateMe(@Valid @RequestBody UpdateProfileRequest request) {
		return userService.updateProfile(CurrentUser.principal().userId(), request);
	}

	@GetMapping("/search")
	public List<UserResponse> search(@RequestParam("q") String query) {
		return userService.search(query);
	}

	@GetMapping("/{id}")
	public UserResponse getById(@PathVariable UUID id) {
		return userService.getProfile(id);
	}
}
