package com.example.webserver.user.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/mypage")
@SecurityRequirement(name = "JwtAuth")
public class MyPageController {

    @GetMapping
    public String myPage() {
        return "인증된 사용자만 볼 수 있는 정보입니다.";
    }
}
