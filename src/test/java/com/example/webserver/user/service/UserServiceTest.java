package com.example.webserver.user.service;

import com.example.webserver.config.JwtTokenProvider;
import com.example.webserver.user.dto.LoginRequest;
import com.example.webserver.user.dto.SignUpRequest;
import com.example.webserver.user.entity.User;
import com.example.webserver.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.AdditionalAnswers;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static net.bytebuddy.matcher.ElementMatchers.any;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class UserServiceTest {

    private UserRepository userRepository = mock(UserRepository.class);
    private PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private JwtTokenProvider jwtTokenProvider = mock(JwtTokenProvider.class);

    private UserServiceImpl userService;

    @BeforeEach
    void setUp() {
        userService = new UserServiceImpl(userRepository, passwordEncoder, jwtTokenProvider);
    }

    @Test
    @DisplayName("회원가입 성공 테스트")
    void signUpSuccessTest() {
        // Given
        SignUpRequest request = new SignUpRequest("testuser", "testpassword");

        when(passwordEncoder.encode("testpassword")).thenReturn("encodedPassword");
        when(userRepository.save(any())).then(AdditionalAnswers.returnsFirstArg());

        // When
        userService.signUp(request);

        // Then
        verify(userRepository).save(any());
    }

    @Test
    @DisplayName("로그인 성공 테스트")
    void loginSuccessTest() {
        // Given
        LoginRequest request = new LoginRequest("testuser", "testpassword");

        User mockUser = new User("testuser", "encodedPassword");
        when(userRepository.findById("testuser")).thenReturn(Optional.of(mockUser));
        when(passwordEncoder.matches("testpassword", "encodedPassword")).thenReturn(true);
        when(jwtTokenProvider.createToken(any())).thenReturn("fake-jwt-token");

        // When
        String token = userService.login(request);

        // Then
        assertEquals("fake-jwt-token", token);
        verify(userRepository).findById("testuser");
    }
}
