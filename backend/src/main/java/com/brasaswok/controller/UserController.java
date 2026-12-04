package com.brasaswok.controller;

import com.brasaswok.dto.user.AdminRoleUpdateRequest;
import com.brasaswok.dto.user.AdminUserCreateRequest;
import com.brasaswok.dto.user.AdminUserUpdateRequest;
import com.brasaswok.dto.user.UpdateProfileRequest;
import com.brasaswok.dto.user.UserResponse;
import com.brasaswok.security.service.UserDetailsImpl;
import com.brasaswok.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PutMapping("/users/profile")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<UserResponse> updateProfile(
            @Valid @RequestBody UpdateProfileRequest request,
            @AuthenticationPrincipal UserDetailsImpl userDetails) {
        return ResponseEntity.ok(userService.updateProfile(userDetails, request));
    }

    @GetMapping("/admin/users")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseEntity<List<UserResponse>> getAllUsers() {
        return ResponseEntity.ok(userService.getAllUsers());
    }

    @GetMapping("/admin/users/{id}")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseEntity<UserResponse> getUserById(@PathVariable Long id) {
        return ResponseEntity.ok(userService.getUserById(id));
    }

    @PostMapping("/admin/users")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseEntity<UserResponse> createUser(@Valid @RequestBody AdminUserCreateRequest request) {
        UserResponse created = userService.createUserByAdmin(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/admin/users/{id}")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseEntity<UserResponse> updateUser(
            @PathVariable Long id,
            @Valid @RequestBody AdminUserUpdateRequest request,
            @AuthenticationPrincipal UserDetailsImpl adminDetails) {
        Long adminId = adminDetails != null ? adminDetails.getId() : null;
        return ResponseEntity.ok(userService.updateUserByAdmin(id, request, adminId));
    }

    @PatchMapping("/admin/users/{id}/role")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseEntity<UserResponse> updateUserRole(
            @PathVariable Long id,
            @Valid @RequestBody AdminRoleUpdateRequest request,
            @AuthenticationPrincipal UserDetailsImpl adminDetails) {
        Long adminId = adminDetails != null ? adminDetails.getId() : null;
        return ResponseEntity.ok(userService.updateUserRole(id, request.getRole(), adminId));
    }

    @PatchMapping("/admin/users/{id}/toggle-status")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseEntity<UserResponse> toggleUserStatus(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetailsImpl adminDetails) {
        Long adminId = adminDetails != null ? adminDetails.getId() : null;
        return ResponseEntity.ok(userService.toggleUserStatus(id, adminId));
    }
}
