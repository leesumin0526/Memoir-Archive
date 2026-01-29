package com.example.webserver.user.controller;

import com.example.webserver.user.dto.LoginRequest;
import com.example.webserver.user.dto.SignUpRequest;
import com.example.webserver.user.service.UserServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.result.MockMvcResultHandlers;

import static net.bytebuddy.matcher.ElementMatchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserServiceImpl userServiceImpl;

    @Test
    @DisplayName("회원가입 API 테스트")
    void signUpTest() throws Exception {
        // Given
        String requestBody = """
            {
                "id": "testuser",
                "password": "testpassword"
            }
        """;

        // When & Then
        mockMvc.perform(MockMvcRequestBuilders.post("/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result", is("회원가입 성공")))
                .andDo(MockMvcResultHandlers.print());

        verify(userServiceImpl).signUp(any(SignUpRequest.class));
    }

    @Test
    @DisplayName("로그인 API 테스트")
    void loginTest() throws Exception {
        // Given
        String token = "fake-jwt-token";
        given(userServiceImpl.login(any(LoginRequest.class))).willReturn(token);

        String requestBody = """
            {
                "id": "testuser",
                "password": "testpassword"
            }
        """;

        // When & Then
        mockMvc.perform(MockMvcRequestBuilders.post("/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result", is("회원가입 성공")))
                .andDo(MockMvcResultHandlers.print());

        verify(userServiceImpl).login(any(LoginRequest.class));
    }
}
