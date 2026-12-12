package com.winwin.auth.service;

import com.winwin.auth.entity.User;
import com.winwin.auth.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock UserRepository users;
    @Mock PasswordEncoder passwords;
    @Mock JwtEncoder tokens;
    @InjectMocks AuthService service;

    private static final String EMAIL = "reader@example.org";

    @Test
    void registrationPersistsTheEncodedPassword() {
        String password = UUID.randomUUID().toString();
        String hash = UUID.randomUUID().toString();
        when(passwords.encode(password)).thenReturn(hash);

        service.register(EMAIL, password);

        var saved = ArgumentCaptor.forClass(User.class);
        verify(users).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getEmail()).isEqualTo(EMAIL);
        assertThat(saved.getValue().getPasswordHash().equals(hash)).isTrue();
    }

    @Test
    void incorrectPasswordCannotIssueAToken() {
        String password = UUID.randomUUID().toString();
        String hash = UUID.randomUUID().toString();
        when(users.findByEmail(EMAIL)).thenReturn(Optional.of(new User(EMAIL, hash)));
        when(passwords.matches(password, hash)).thenReturn(false);

        assertThatThrownBy(() -> service.login(EMAIL, password))
                .isInstanceOf(BadCredentialsException.class);
        verifyNoInteractions(tokens);
    }
}
