package com.pathshala.service;

import com.pathshala.dto.request.LoginRequest;
import com.pathshala.dto.request.RegisterRequest;
import com.pathshala.dto.request.TokenRefreshRequest;
import com.pathshala.dto.response.AuthResponse;

public interface AuthenticationService {
    AuthResponse register(RegisterRequest registerRequest);
    AuthResponse login(LoginRequest loginRequest);
    AuthResponse refreshToken(TokenRefreshRequest refreshRequest);
    void logout(String email);
}
