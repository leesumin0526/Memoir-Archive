package com.example.webserver.user.service;

import com.example.webserver.apiPayload.code.status.ErrorStatus;
import com.example.webserver.apiPayload.exception.handler.UserHandler;
import com.example.webserver.config.JwtTokenProvider;
import com.example.webserver.user.entity.User;
import com.example.webserver.user.dto.LoginRequest;
import com.example.webserver.user.dto.SignUpRequest;
import com.example.webserver.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService{

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    @Override
    public void signUp(SignUpRequest request) {
        String encodedPassword = passwordEncoder.encode(request.getPassword());

        User user = User.builder()
                .username(request.getUsername())
                .password(encodedPassword)
                .build();

        userRepository.save(user);
    }

    @Override
    public String login(LoginRequest request) {
        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new UserHandler(ErrorStatus.USER_NOT_FOUND));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new UserHandler(ErrorStatus.INVALID_PASSWORD);
        }

        return jwtTokenProvider.createToken(user.getUsername());
    }
}

