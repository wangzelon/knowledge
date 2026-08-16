package com.whaa.knowledge.auth.controller;

import com.whaa.knowledge.common.ApiResponse;
import com.whaa.knowledge.auth.service.AuthService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.*;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class AuthController {
    private final AuthService service;

    AuthController(AuthService service) {
        this.service = service;
    }

    @PostMapping("/auth/login")
    ApiResponse<AuthService.LoginResult> login(@RequestBody LoginRequest r) {
        return ApiResponse.ok(service.login(r.username(), r.password()));
    }

    @GetMapping("/me")
    ApiResponse<AuthService.UserView> me(Authentication a) {
        return ApiResponse.ok(service.byId(Long.parseLong(a.getName())));
    }

    @PutMapping("/me")
    ApiResponse<AuthService.UserView> updateMe(@RequestBody UpdateProfileRequest r, Authentication a) {
        return ApiResponse.ok(service.updateProfile(Long.parseLong(a.getName()), r.displayName(), r.avatar(), r.signature()));
    }

    @GetMapping("/admin/users")
    ApiResponse<List<AuthService.UserView>> users() {
        return ApiResponse.ok(service.list());
    }

    @PostMapping("/admin/users")
    ApiResponse<AuthService.UserView> create(@Valid @RequestBody CreateUserRequest r) {
        return ApiResponse.ok(service.create(r.username(), r.password(), r.displayName(), r.roles()));
    }

    @PutMapping("/admin/users/{id}")
    ApiResponse<AuthService.UserView> update(@PathVariable long id, @Valid @RequestBody UpdateUserRequest r) {
        return ApiResponse.ok(service.updateUser(id, r.displayName(), r.roles()));
    }

    record LoginRequest(@NotBlank String username, @NotBlank String password) {
    }

    record CreateUserRequest(@NotBlank @Size(min = 3, max = 64) @Pattern(regexp = "^[A-Za-z0-9]+$", message = "用户名只能包含英文字母和数字") String username,
                             @NotBlank @Size(min = 8) String password, @NotBlank @Size(max = 100) String displayName,
                             @NotEmpty List<String> roles) {
    }

    record UpdateUserRequest(@NotBlank @Size(max = 100) String displayName, @NotEmpty List<String> roles) {
    }

    record UpdateProfileRequest(@NotBlank @Size(max = 100) String displayName, @Size(max = 32) String avatar,
                                @Size(max = 200) String signature) {
    }
}
