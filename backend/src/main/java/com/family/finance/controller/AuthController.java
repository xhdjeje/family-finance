package com.family.finance.controller;

import com.family.finance.common.Result;
import com.family.finance.dto.AuthResponse;
import com.family.finance.dto.LoginRequest;
import com.family.finance.dto.RegisterRequest;
import com.family.finance.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public Result<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return Result.success(authService.register(request));
    }

    @PostMapping("/login")
    public Result<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return Result.success(authService.login(request));
    }

    @PostMapping("/refresh")
    public Result<AuthResponse> refresh(@RequestBody String refreshToken) {
        return Result.success(authService.refreshToken(refreshToken));
    }
}
