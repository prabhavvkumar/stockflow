package com.stockflow.service;

import com.stockflow.dto.LoginRequest;
import com.stockflow.dto.LoginResponse;
import com.stockflow.dto.UserResponse;
import com.stockflow.entity.User;
import com.stockflow.exception.InvalidCredentialsException;
import com.stockflow.repository.UserRepository;
import java.util.Locale;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class LoginService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final String unknownUserHash;

    public LoginService(UserRepository userRepository, PasswordEncoder passwordEncoder,
            TokenService tokenService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.unknownUserHash = passwordEncoder.encode("no-such-user");
    }

    public LoginResponse login(LoginRequest request) {
        Optional<User> found = userRepository.findByEmail(request.email().toLowerCase(Locale.ROOT));

        // Compare even when the email is unknown. A faster reply would reveal which emails exist.
        String hash = found.map(User::getPasswordHash).orElse(unknownUserHash);
        boolean passwordMatches = passwordEncoder.matches(request.password(), hash);

        // One error for every case, so an attacker cannot tell what was wrong.
        User user = found
                .filter(candidate -> passwordMatches && candidate.isActive())
                .orElseThrow(InvalidCredentialsException::new);

        return new LoginResponse(
                tokenService.createToken(user), tokenService.getLifetimeSeconds(), UserResponse.from(user));
    }
}
