package com.courseqa.controller;

import com.courseqa.dto.RoleDto;
import com.courseqa.dto.RoleUpdateRequest;
import com.courseqa.dto.UserCreateRequest;
import com.courseqa.dto.UserStatusRequest;
import com.courseqa.dto.UserSummary;
import com.courseqa.dto.UserUpdateRequest;
import com.courseqa.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private final UserService userService;

    public AdminUserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/users")
    public List<UserSummary> listUsers(@RequestParam(required = false) String search,
                                       @RequestParam(required = false) String role) {
        return userService.listUsers(search, role);
    }

    @PostMapping("/users")
    public UserSummary createUser(@Valid @RequestBody UserCreateRequest request) {
        return userService.createUser(request);
    }

    @PutMapping("/users/{id}")
    public UserSummary updateUser(@PathVariable Long id,
                                  @Valid @RequestBody UserUpdateRequest request,
                                  Authentication authentication) {
        return userService.updateUser(id, request, authentication);
    }

    @PatchMapping("/users/{id}/status")
    public UserSummary updateUserStatus(@PathVariable Long id,
                                        @Valid @RequestBody UserStatusRequest request,
                                        Authentication authentication) {
        return userService.setUserActive(id, Boolean.TRUE.equals(request.active()), authentication);
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id, Authentication authentication) {
        userService.deleteUser(id, authentication);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/roles")
    public List<RoleDto> listRoles() {
        return userService.listRoles();
    }

    @PutMapping("/roles/{id}")
    public RoleDto updateRole(@PathVariable Long id, @Valid @RequestBody RoleUpdateRequest request) {
        return userService.updateRole(id, request);
    }
}
