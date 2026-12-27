package com.stockflow.service;

import com.stockflow.dto.CreateUserRequest;
import com.stockflow.dto.UserResponse;
import com.stockflow.entity.Role;
import com.stockflow.entity.User;
import com.stockflow.exception.EmailAlreadyUsedException;
import com.stockflow.exception.NotFoundException;
import com.stockflow.exception.OwnAccountChangeException;
import com.stockflow.repository.UserRepository;
import java.util.List;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse create(CreateUserRequest request) {
        String email = request.email().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyUsedException();
        }

        String passwordHash = passwordEncoder.encode(request.password());
        User user = new User(request.fullName().trim(), email, passwordHash, request.role());

        try {
            return UserResponse.from(userRepository.saveAndFlush(user));
        } catch (DataIntegrityViolationException e) {
            // Another request used the same email after our check above.
            throw new EmailAlreadyUsedException();
        }
    }

    @Transactional(readOnly = true)
    public UserResponse getUser(Long id) {
        return UserResponse.from(findUser(id));
    }

    @Transactional(readOnly = true)
    public List<UserResponse> listUsers() {
        return userRepository.findAll(Sort.by("fullName")).stream().map(UserResponse::from).toList();
    }

    @Transactional
    public UserResponse changeRole(Long id, Role role, Long adminId) {
        rejectOwnAccount(id, adminId);
        User user = findUser(id);
        // No save() needed: Hibernate notices the change and updates the row at commit.
        user.setRole(role);
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse changeActive(Long id, boolean active, Long adminId) {
        rejectOwnAccount(id, adminId);
        User user = findUser(id);
        user.setActive(active);
        return UserResponse.from(user);
    }

    private User findUser(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new NotFoundException("User"));
    }

    // Otherwise the only admin could lock everyone out of admin work.
    private void rejectOwnAccount(Long id, Long adminId) {
        if (id.equals(adminId)) {
            throw new OwnAccountChangeException();
        }
    }
}
