package com.optomist.backend_app.service;

import com.optomist.backend_app.dto.AuthResponse;
import com.optomist.backend_app.dto.LoginRequest;
import com.optomist.backend_app.dto.RegisterRequest;
import com.optomist.backend_app.model.enums.Role;
import com.optomist.backend_app.model.User;
import com.optomist.backend_app.repository.UserRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Service
public class AuthService {
    
    private static final Pattern PASSWORD_PATTERN = Pattern.compile("^(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{10,}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[\\w-\\.]+@([\\w-]+\\.)+[\\w-]{2,4}$");

    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private AuthenticationManager authenticationManager;
    
    @Transactional
    public AuthResponse register(RegisterRequest request, HttpServletRequest httpServletRequest, HttpServletResponse httpServletResponse){
        try {
            validateRegistrationRequest(request);

            if(userRepository.findByEmail(request.email()) != null){
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already in use");
            }

            LocalDate dateOfBirth = parseDateOfBirth(request.dateOfBirth());
            ensureAtLeast18(dateOfBirth);
            String hashedPassword = passwordEncoder.encode(request.password());

            User user = new User();
            user.setName(request.name());
            user.setEmail(request.email());
            user.setPasswordHash(hashedPassword);
            user.setDateOfBirth(dateOfBirth);
            user.setCreatedAt(LocalDateTime.now());
            user.setUpdatedAt(LocalDateTime.now());
            user.setEmailVerified(false);
            user.setRole(Role.CUSTOMER);

            userRepository.save(user);

            Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password())
            );

            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(authentication);
            SecurityContextHolder.setContext(context);

            new HttpSessionSecurityContextRepository()
                .saveContext(context, httpServletRequest, httpServletResponse);

            return new AuthResponse(true, "Registration successful");
        } catch (ResponseStatusException e) {
            throw e;
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Unable to create account with the provided data", e);
        } catch (RuntimeException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Registration failed", e);
        }
    }

    public AuthResponse login(LoginRequest request, HttpServletRequest httpServletRequest, HttpServletResponse httpServletResponse){
        try {
            if(request.email() == null || request.email().isBlank()){
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email is required");
            }

            if(request.password() == null || request.password().isBlank()){
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password is required");
            }

            Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password())
            );

            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(authentication);
            SecurityContextHolder.setContext(context);

            new HttpSessionSecurityContextRepository()
                .saveContext(context, httpServletRequest, httpServletResponse);

            return new AuthResponse(true, "Login successful");
        } catch (ResponseStatusException e) {
            throw e;
        } catch (AuthenticationException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password", e);
        } catch (RuntimeException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Login failed", e);
        }
    }

    private void validateRegistrationRequest(RegisterRequest request) {
        if(request == null){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Registration payload is required");
        }

        if(request.name() == null || request.name().isBlank()){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Name is required");
        }
        
        if(request.email() == null || request.email().isBlank()){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email is required");
        }

        if(request.password() == null || request.password().isBlank()){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password is required");
        }
        
        if(!PASSWORD_PATTERN.matcher(request.password()).matches()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be at least 10 characters, include 1 uppercase letter, 1 number, and 1 symbol");
        }

        if(!EMAIL_PATTERN.matcher(request.email()).matches()){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email format is invalid");
        }

        if(request.dateOfBirth() == null || request.dateOfBirth().isBlank()){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Date of birth is required");
        }
    }

    private LocalDate parseDateOfBirth(String value){
        try {
            return LocalDate.parse(value);
        } catch (java.time.format.DateTimeParseException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Date of birth must be in yyyy-MM-dd format", e);
        }
    }

    private void ensureAtLeast18(LocalDate dateOfBirth) {
        if (dateOfBirth.plusYears(18).isAfter(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "User must be at least 18 years old");
        }
    }
}
