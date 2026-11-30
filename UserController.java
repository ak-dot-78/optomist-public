package com.optomist.backend_app.controller;

import com.optomist.backend_app.dto.UserResponse;
import com.optomist.backend_app.dto.UserUpdateRequest;
import com.optomist.backend_app.dto.UserUpdatePasswordRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.validation.annotation.Validated;
import com.optomist.backend_app.service.UserService;
import java.util.List;
import java.util.UUID;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.RequestParam;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;


@RestController
@RequestMapping("/api/users")
@Validated
public class UserController {

    @Autowired
    private UserService userService;

    @GetMapping
    public ResponseEntity<List<UserResponse>> getAllUsers() {
        return ResponseEntity.ok(userService.getAllUsers());
    }

    @GetMapping("/role")
    public List<UserResponse> getUsersByRole(@RequestParam String role) {
        return userService.getUsersByRole(role);
    }
    

    @GetMapping("/current_user")
    public ResponseEntity<UserResponse> getAuthenticatedUser() {
        return ResponseEntity.ok(userService.getAuthenticatedUser());
    }

    @PutMapping("/current_user")
    public ResponseEntity<UserResponse> updateAuthenticatedUser(
        @Valid @RequestBody UserUpdateRequest user,
        HttpServletRequest request,
        HttpServletResponse response
    ) {
        ResponseEntity<UserResponse> updatedUser = ResponseEntity.ok(userService.updateUser(userService.getAuthenticatedUser().id(), user));
        new HttpSessionSecurityContextRepository().saveContext(SecurityContextHolder.getContext(), request, response);
        return updatedUser;
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserResponse> getUserById(@PathVariable UUID id) {
        return ResponseEntity.ok(userService.getUserById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<UserResponse> updateUser(
        @PathVariable UUID id,
        @Valid @RequestBody UserUpdateRequest user,
        HttpServletRequest request,
        HttpServletResponse response
    ) {
        ResponseEntity<UserResponse> updatedUser = ResponseEntity.ok(userService.updateUser(id, user));
        new HttpSessionSecurityContextRepository().saveContext(SecurityContextHolder.getContext(), request, response);
        return updatedUser;
    }

    @PutMapping("/{id}/password")
    public ResponseEntity<UserResponse> updateUserPassword(
        @PathVariable UUID id,
        @Valid @RequestBody UserUpdatePasswordRequest user,
        HttpServletRequest request,
        HttpServletResponse response
    ) {
        ResponseEntity<UserResponse> updatedUser = ResponseEntity.ok(userService.updateUserPassword(id, user));
        new HttpSessionSecurityContextRepository().saveContext(SecurityContextHolder.getContext(), request, response);
        return updatedUser;
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable UUID id) {
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }

}
