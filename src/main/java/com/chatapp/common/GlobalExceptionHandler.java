package com.chatapp.common;

import com.chatapp.auth.InvalidTokenException;
import com.chatapp.search.SearchUnavailableException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(MethodArgumentNotValidException.class)
	ResponseEntity<ApiErrorResponse> validation(MethodArgumentNotValidException ex) {
		Map<String, String> fields = new LinkedHashMap<>();
		for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
			fields.put(fieldError.getField(), fieldError.getDefaultMessage());
		}
		return ResponseEntity.badRequest()
				.body(ApiErrorResponse.of(400, "validation_error", "Request validation failed", fields));
	}

	@ExceptionHandler(ConflictException.class)
	ResponseEntity<ApiErrorResponse> conflict(ConflictException ex) {
		return ResponseEntity.status(HttpStatus.CONFLICT)
				.body(ApiErrorResponse.of(409, "conflict", ex.getMessage()));
	}

	@ExceptionHandler(BadRequestException.class)
	ResponseEntity<ApiErrorResponse> badRequest(BadRequestException ex) {
		return ResponseEntity.status(HttpStatus.BAD_REQUEST)
				.body(ApiErrorResponse.of(400, "bad_request", ex.getMessage()));
	}

	@ExceptionHandler(ForbiddenException.class)
	ResponseEntity<ApiErrorResponse> forbidden(ForbiddenException ex) {
		return ResponseEntity.status(HttpStatus.FORBIDDEN)
				.body(ApiErrorResponse.of(403, "forbidden", ex.getMessage()));
	}

	@ExceptionHandler(NotFoundException.class)
	ResponseEntity<ApiErrorResponse> notFound(NotFoundException ex) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND)
				.body(ApiErrorResponse.of(404, "not_found", ex.getMessage()));
	}

	@ExceptionHandler(SearchUnavailableException.class)
	ResponseEntity<ApiErrorResponse> searchUnavailable(SearchUnavailableException ex) {
		return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
				.body(ApiErrorResponse.of(503, "search_unavailable", ex.getMessage()));
	}

	@ExceptionHandler({ InvalidTokenException.class, BadCredentialsException.class })
	ResponseEntity<ApiErrorResponse> unauthorized(AuthenticationException ex) {
		return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
				.body(ApiErrorResponse.of(401, "unauthorized", ex.getMessage()));
	}
}
