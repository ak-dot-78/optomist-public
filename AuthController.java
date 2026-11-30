package com.optomist.backend_app.controller;
import org.springframework.beans.factory.annotation.Autowired;
import com.optomist.backend_app.service.AuthService;
import com.optomist.backend_app.dto.AuthResponse;
import com.optomist.backend_app.dto.RegisterRequest;
import com.optomist.backend_app.dto.LoginRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.validation.annotation.Validated;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
@Validated
public class AuthController {
    
    @Autowired
    private AuthService authService;

    @PostMapping("/users")
    public ResponseEntity<AuthResponse> register(@RequestBody RegisterRequest request, HttpServletRequest httpServletRequest, HttpServletResponse httpServletResponse){
        return ResponseEntity.ok(authService.register(request, httpServletRequest, httpServletResponse));
    }

    @PostMapping("/sessions")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpServletRequest, HttpServletResponse httpServletResponse){
        return ResponseEntity.ok(authService.login(request, httpServletRequest, httpServletResponse));
    }
}
