package com.winwin.auth.controller;

import com.winwin.auth.dto.LoginRequest;
import com.winwin.auth.dto.LoginResponse;
import com.winwin.auth.dto.RegisterRequest;
import com.winwin.auth.http.DataApiPaths;
import com.winwin.auth.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AuthController {
    private final AuthService auth;

    @PostMapping(DataApiPaths.REGISTER)
    @ResponseStatus(HttpStatus.CREATED)
    public void register(@Valid @RequestBody RegisterRequest request) {
        auth.register(request.getEmail(), request.getPassword());
    }

    @PostMapping(DataApiPaths.LOGIN)
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return new LoginResponse(auth.login(request.getEmail(), request.getPassword()));
    }
}
