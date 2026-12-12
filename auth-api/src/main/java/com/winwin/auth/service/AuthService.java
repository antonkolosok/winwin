package com.winwin.auth.service;

import com.winwin.auth.entity.User;
import com.winwin.auth.exception.EmailAlreadyRegisteredException;
import com.winwin.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final JwtEncoder tokens;

    public void register(String email, String password) {
        var user = new User(email, passwords.encode(password));
        try {
            users.saveAndFlush(user);
        } catch (DataIntegrityViolationException ex) {
            throw new EmailAlreadyRegisteredException(ex);
        }
    }

    public String login(String email, String password) {
        User user = users.findByEmail(email)
                .filter(candidate -> passwords.matches(password, candidate.getPasswordHash()))
                .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));

        Instant now = Instant.now();
        var claims = JwtClaimsSet.builder().subject(user.getId().toString())
                .issuedAt(now).expiresAt(now.plus(1, ChronoUnit.HOURS)).build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        return tokens.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
