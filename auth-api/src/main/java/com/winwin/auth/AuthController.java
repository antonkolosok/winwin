package com.winwin.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

import static java.nio.charset.StandardCharsets.UTF_8;

@RestController
@RequestMapping("/api/auth")
class AuthController {
    record Credentials(@NotBlank @Email @Size(max = 254) String email, @NotBlank String password) {
        Credentials {
            if (email != null) email = email.trim().toLowerCase(Locale.ROOT);
        }

        boolean tooLong() {
            return password.getBytes(UTF_8).length > 72;
        }
    }

    record LoginResponse(String token) {}

    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final JwtEncoder encoder;

    AuthController(UserRepository users, PasswordEncoder passwords, JwtEncoder encoder) {
        this.users = users;
        this.passwords = passwords;
        this.encoder = encoder;
    }

    @PostMapping("/register")
    ResponseEntity<Void> register(@Valid @RequestBody Credentials credentials) {
        if (credentials.tooLong()) return ResponseEntity.badRequest().build();
        try {
            users.saveAndFlush(new User(credentials.email(), passwords.encode(credentials.password())));
        } catch (DataIntegrityViolationException conflict) {
            return ResponseEntity.status(409).build();
        }
        return ResponseEntity.status(201).build();
    }

    @PostMapping("/login")
    ResponseEntity<LoginResponse> login(@Valid @RequestBody Credentials credentials) {
        User user = users.findByEmail(credentials.email()).orElse(null);
        if (user == null || credentials.tooLong() || !passwords.matches(credentials.password(), user.passwordHash())) {
            return ResponseEntity.status(401).build();
        }

        Instant now = Instant.now();
        var claims = JwtClaimsSet.builder().subject(user.id().toString())
                .issuedAt(now).expiresAt(now.plus(1, ChronoUnit.HOURS)).build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        String jwt = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return ResponseEntity.ok(new LoginResponse(jwt));
    }
}
