package com.chatapp.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record LoginRequest(
		@NotBlank @Email String email,
		@NotBlank String password,
		@NotNull DeviceType deviceType) {
}
