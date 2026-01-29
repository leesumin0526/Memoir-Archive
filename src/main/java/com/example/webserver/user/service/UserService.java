package com.example.webserver.user.service;

import com.example.webserver.user.dto.LoginRequest;
import com.example.webserver.user.dto.SignUpRequest;


public interface UserService {
    void signUp(SignUpRequest request);
    String login(LoginRequest request);

}

