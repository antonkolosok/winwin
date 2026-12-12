package com.winwin.auth.exception;

import com.winwin.auth.dto.LoginRequest;
import com.winwin.auth.validation.MaxUtf8Bytes;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.RestClientException;

@RestControllerAdvice
class ApiErrors {
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Void> invalidRequest(MethodArgumentNotValidException ex) {
        var errors = ex.getBindingResult();
        // An oversized password on an otherwise valid login is an authentication failure.
        if (errors.getTarget() instanceof LoginRequest && errors.getAllErrors().stream()
                .allMatch(error -> error instanceof FieldError field && "password".equals(field.getField())
                        && MaxUtf8Bytes.class.getSimpleName().equals(field.getCode()))) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.badRequest().build();
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    void unreadableBody() {}

    @ExceptionHandler(BadCredentialsException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    void invalidCredentials() {}

    @ExceptionHandler(EmailAlreadyRegisteredException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    void duplicateEmail() {}

    @ExceptionHandler(RestClientException.class)
    @ResponseStatus(HttpStatus.BAD_GATEWAY)
    void upstreamFailure() {}
}
