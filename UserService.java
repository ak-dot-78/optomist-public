package com.optomist.backend_app.service;

import com.optomist.backend_app.dto.UserResponse;
import com.optomist.backend_app.dto.UserUpdateRequest;
import com.optomist.backend_app.dto.UserUpdatePasswordRequest;
import com.optomist.backend_app.model.User;
import com.optomist.backend_app.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.regex.Pattern;

@Service
public class UserService {

	private static final Pattern PASSWORD_PATTERN = Pattern.compile("^(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{10,}$");

    @Autowired
    private UserRepository userRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

	public List<UserResponse> getAllUsers() {
		List<User> users = userRepository.findAll();
		
		return users.stream()
			.map(this::toUserResponse)
			.toList();
	}

	public List<UserResponse> getUsersByRole(String role) {
		List<User> users = userRepository.findAllByRole(role);
		
		return users.stream()
			.map(this::toUserResponse)
			.toList();
	}

	public UserResponse getUserById(UUID id) {
		enforceSelfOrAdmin(id);

		User user = userRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
		
		return toUserResponse(user);
	}

	public UserResponse getAuthenticatedUser() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || !authentication.isAuthenticated()) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User is not authenticated");
		}

		String email = authentication.getName();
		User user = userRepository.findByEmail(email);
		if (user == null) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Authenticated user not found");
		}

		return toUserResponse(user);
	}

	public UserResponse updateUser(UUID id, UserUpdateRequest user) {
		if (user == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "User payload is required");
		}

		User currentUser = getCurrentUserOrThrow();
		enforceSelfOrAdmin(id);

        User existingUser = userRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        ensureEmailIsAvailable(user.email(), existingUser.getId());
        existingUser.setName(user.name());
        existingUser.setEmail(user.email());
        if (user.emailVerified() != null) {
        	existingUser.setEmailVerified(user.emailVerified());
        }
        if (user.password() != null && !user.password().isBlank()) {
        	if (!PASSWORD_PATTERN.matcher(user.password()).matches()) {
        		throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be at least 10 characters, include 1 uppercase letter, 1 number, and 1 symbol");
        	}

        	existingUser.setPasswordHash(passwordEncoder.encode(user.password()));
        }
        existingUser.setUpdatedAt(LocalDateTime.now());

        userRepository.save(existingUser);
        if (currentUser.getId().equals(existingUser.getId())) {
	        refreshAuthentication(existingUser);
        }
        return toUserResponse(existingUser);
	}

	public UserResponse updateUserPassword(UUID id, UserUpdatePasswordRequest user) {
		if (user == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "User payload is required");
		}

		User currentUser = getCurrentUserOrThrow();
		enforceSelfOrAdmin(id);
		
		if (user.newPassword() == null || user.newPassword().isEmpty()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "New password is required");
		}

		if (user.currentPassword() == null || user.currentPassword().isEmpty()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Current password is required");
		}

		if (user.currentPassword().equals(user.newPassword())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "New password must be different from the current password");
		}

        User existingUser = userRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

		if (!passwordEncoder.matches(user.currentPassword(), existingUser.getPasswordHash())) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Current password is incorrect");
		}

		if (!PASSWORD_PATTERN.matcher(user.newPassword()).matches()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be at least 10 characters, include 1 uppercase letter, 1 number, and 1 symbol");
		}

		String hashedPassword = passwordEncoder.encode(user.newPassword());
		existingUser.setPasswordHash(hashedPassword);
		existingUser.setUpdatedAt(LocalDateTime.now());

		userRepository.save(existingUser);
		if (currentUser.getId().equals(existingUser.getId())) {
			refreshAuthentication(existingUser);
		}
		return toUserResponse(existingUser);
	}

	public void deleteUser(UUID id) {
		enforceSelfOrAdmin(id);

        if (!userRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
        }

        userRepository.deleteById(id);
    }

	private UserResponse toUserResponse(User user) {
		return new UserResponse(
			user.getId(),
			user.getName(),
			user.getEmail(),
			user.getCreatedAt(),
			user.getUpdatedAt(),
			user.getEmailVerified(),
			user.getRole()
		);
	}

	private void enforceSelfOrAdmin(UUID targetUserId) {
		User currentUser = getCurrentUserOrThrow();
		boolean isAdmin = currentUser.getRole() != null && "admin".equalsIgnoreCase(currentUser.getRole().name());
		if (!isAdmin && !currentUser.getId().equals(targetUserId)) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only access your own user record");
		}
	}

	private void ensureEmailIsAvailable(String email, UUID currentUserId) {
		User existingUser = userRepository.findByEmail(email);
		if (existingUser != null && !existingUser.getId().equals(currentUserId)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already in use");
		}
	}

	private User getCurrentUserOrThrow() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || !authentication.isAuthenticated()) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User is not authenticated");
		}

		User currentUser = userRepository.findByEmail(authentication.getName());
		if (currentUser == null) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Authenticated user not found");
		}

		return currentUser;
	}

	private void refreshAuthentication(User currentUser) {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || !authentication.isAuthenticated()) {
			return;
		}

		Authentication refreshedAuthentication = UsernamePasswordAuthenticationToken.authenticated(
			currentUser.getEmail(),
			currentUser.getPasswordHash(),
			authentication.getAuthorities()
		);

		var context = SecurityContextHolder.createEmptyContext();
		context.setAuthentication(refreshedAuthentication);
		SecurityContextHolder.setContext(context);
	}
}
