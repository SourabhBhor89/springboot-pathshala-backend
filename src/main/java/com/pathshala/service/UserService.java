package com.pathshala.service;

import com.pathshala.dto.request.RegisterRequest;
import com.pathshala.dto.response.UserResponse;
import com.pathshala.entity.User;

import java.util.Optional;

public interface UserService {
    UserResponse createUser(RegisterRequest registerRequest);
    Optional<User> getUserByEmail(String email);
    boolean existsByEmail(String email);
}
