package com.marketplace.controller;

import com.marketplace.domain.model.User;
import com.marketplace.domain.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
@DisplayName("Тесты для AuthController")
class AuthControllerTests {

    @Mock
    private UserService userService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        AuthController controller = new AuthController(userService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("Успешный вход возвращает 200 с токеном и данными пользователя")
    void loginWithValidCredentialsTest() throws Exception {
        User user = new User("admin", "adminPass", "ADMIN");
        user.setId(1L);
        String token = "mocked-token";

        when(userService.login("admin", "adminPass")).thenReturn(true);
        when(userService.getCurrentUser()).thenReturn(user);
        when(userService.generateToken("admin")).thenReturn(token);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "admin", "password": "adminPass"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Успешный вход"))
                .andExpect(jsonPath("$.username").value("admin"))
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.token").value(token));
    }

    @Test
    @DisplayName("Вход с пустым логином возвращает 400 Bad Request")
    void loginWhenUsernameIsEmptyTest() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "", "password": "123"}
                                """))
                .andExpect(status().isBadRequest());
        verify(userService, never()).login(anyString(), anyString());
    }

    @Test
    @DisplayName("Вход с null логином возвращает 400 Bad Request")
    void loginWhenUsernameIsNullTest() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"password": "123"}
                                """))
                .andExpect(status().isBadRequest());
        verify(userService, never()).login(anyString(), anyString());
    }

    @Test
    @DisplayName("Вход с пустым паролем возвращает 400 Bad Request")
    void loginWhenPasswordIsEmptyTest() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "user", "password": ""}
                                """))
                .andExpect(status().isBadRequest());
        verify(userService, never()).login(anyString(), anyString());
    }

    @Test
    @DisplayName("Вход с null паролем возвращает 400 Bad Request")
    void loginWhenPasswordIsNullTest() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "user"}
                                """))
                .andExpect(status().isBadRequest());
        verify(userService, never()).login(anyString(), anyString());
    }

    @Test
    @DisplayName("Вход с неверными учётными данными возвращает 401 Unauthorized")
    void loginWhenCredentialsInvalidTest() throws Exception {
        when(userService.login("wrong", "wrong")).thenReturn(false);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "wrong", "password": "wrong"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Неверное имя пользователя или пароль"));
    }

    @Test
    @DisplayName("Вход выбрасывает исключение — возвращает 500 Internal Server Error")
    void loginThrowsExceptionTest() throws Exception {
        when(userService.login(anyString(), anyString()))
                .thenThrow(new RuntimeException("DB unavailable"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "admin", "password": "pass"}
                                """))
                .andExpect(status().isInternalServerError());
    }

    @Test
    @DisplayName("Успешный выход возвращает 200 с подтверждением")
    void logoutWhenUserIsLoggedInTest() throws Exception {
        User user = new User("user", "userPass", "USER");
        user.setId(2L);
        when(userService.isLoggedIn()).thenReturn(true);
        when(userService.getCurrentUser()).thenReturn(user);

        mockMvc.perform(post("/api/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Выход выполнен успешно"))
                .andExpect(jsonPath("$.username").value("user"));

        verify(userService).logout();
    }

    @Test
    @DisplayName("Выход при отсутствии сессии возвращает 401 Unauthorized")
    void logoutWhenUserNotLoggedInTest() throws Exception {
        when(userService.isLoggedIn()).thenReturn(false);

        mockMvc.perform(post("/api/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Пользователь не аутентифицирован"));
    }

    @Test
    @DisplayName("Выход выбрасывает исключение — возвращает 500 Internal Server Error")
    void logoutThrowsExceptionTest() throws Exception {
        when(userService.isLoggedIn()).thenReturn(true);
        when(userService.getCurrentUser()).thenThrow(new RuntimeException("Session corrupt"));

        mockMvc.perform(post("/api/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isInternalServerError());
    }
}