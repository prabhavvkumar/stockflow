package com.stockflow.controller;

import com.stockflow.dto.ChangeActiveRequest;
import com.stockflow.dto.ChangeRoleRequest;
import com.stockflow.dto.CreateUserRequest;
import com.stockflow.dto.UserResponse;
import com.stockflow.service.UserService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// SecurityConfig allows only admins here.
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public List<UserResponse> list() {
        return userService.listUsers();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(@Valid @RequestBody CreateUserRequest request) {
        return userService.create(request);
    }

    @PatchMapping("/{id}/role")
    public UserResponse changeRole(@PathVariable Long id, @Valid @RequestBody ChangeRoleRequest request,
            @AuthenticationPrincipal Jwt token) {
        return userService.changeRole(id, request.role(), userId(token));
    }

    @PatchMapping("/{id}/active")
    public UserResponse changeActive(@PathVariable Long id, @Valid @RequestBody ChangeActiveRequest request,
            @AuthenticationPrincipal Jwt token) {
        return userService.changeActive(id, request.active(), userId(token));
    }

    private Long userId(Jwt token) {
        return Long.valueOf(token.getSubject());
    }
}
