package com.stockflow.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.stockflow.dto.LoginRequest;
import com.stockflow.entity.Role;
import com.stockflow.entity.User;
import com.stockflow.exception.InvalidCredentialsException;
import com.stockflow.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class LoginServiceTest {

    private final UserRepository userRepository = mock(UserRepository.class);
    private final TokenService tokenService = mock(TokenService.class);
    // Strength 4 is the fastest setting, which keeps the tests quick.
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
    private final LoginService loginService =
            new LoginService(userRepository, passwordEncoder, tokenService);
    private User user;

    @BeforeEach
    void createUser() {
        user = new User("Asha Rao", "asha@example.com", passwordEncoder.encode("right-password"), Role.STAFF);
        when(userRepository.findByEmail("asha@example.com")).thenReturn(Optional.of(user));
    }

    @Test
    void returnsATokenForTheRightPassword() {
        when(tokenService.createToken(user)).thenReturn("signed-token");

        assertThat(loginService.login(new LoginRequest("ASHA@example.com", "right-password")).token())
                .isEqualTo("signed-token");
    }

    @Test
    void rejectsAWrongPassword() {
        assertRejected("asha@example.com", "wrong-password");
    }

    @Test
    void rejectsAnUnknownEmail() {
        assertRejected("nobody@example.com", "right-password");
    }

    @Test
    void rejectsADisabledUser() {
        user.setActive(false);
        assertRejected("asha@example.com", "right-password");
    }

    private void assertRejected(String email, String password) {
        assertThatThrownBy(() -> loginService.login(new LoginRequest(email, password)))
                .isInstanceOf(InvalidCredentialsException.class);
        verify(tokenService, never()).createToken(any());
    }
}
