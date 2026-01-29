package com.example.webserver.user.controller;

import com.example.webserver.apiPayload.ApiResponse;
import com.example.webserver.apiPayload.code.status.ErrorStatus;
import com.example.webserver.auth.service.AuthService;
import com.example.webserver.auth.service.AuthServiceImpl;
import com.example.webserver.common.swagger.ApiErrorCodeExamples;
import com.example.webserver.user.dto.LoginRequest;
import com.example.webserver.user.dto.SignUpRequest;
import com.example.webserver.user.service.UserService;
import com.example.webserver.user.service.UserServiceImpl;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PostMapping("/signup")
    @Operation(summary = "회원가입 API", description = "Id와 Password를 요청에 넣어주시면 됩니다.")
    public ResponseEntity<ApiResponse<String>> signUp(@RequestBody SignUpRequest request) {
        userService.signUp(request);
        return ResponseEntity.ok(ApiResponse.onSuccess("회원가입 성공"));
    }

    @PostMapping("/login")
    @ApiErrorCodeExamples({
            ErrorStatus.USER_NOT_FOUND,
            ErrorStatus.INVALID_PASSWORD
    })
    public ResponseEntity<Map<String, String>> login(@RequestBody LoginRequest request) {
        String token = userService.login(request);
        Map<String, String> response = new HashMap<>();
        response.put("token", token);
        return ResponseEntity.ok(response);
    }
}