package com.marketplace.controller;

import com.marketplace.domain.service.ProductService;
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

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
@DisplayName("Тесты для MetricsController")
class MetricsControllerTests {

    @Mock
    private ProductService productService;

    @Mock
    private UserService userService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        MetricsController controller = new MetricsController(productService, userService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("Получение метрик возвращает 403 Forbidden, если пользователь не админ")
    void getMetricsWhenUserIsNotAdminTest() throws Exception {
        when(userService.isAdmin()).thenReturn(false);

        mockMvc.perform(get("/api/metrics")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Доступ разрешён только администраторам"));
    }

    @Test
    @DisplayName("Получение метрик возвращает 200 OK и непустую мапу при наличии прав админа")
    void getMetricsWhenUserIsAdminTest() throws Exception {
        when(userService.isAdmin()).thenReturn(true);
        when(productService.getSystemMetrics()).thenReturn(createSampleMetrics());

        mockMvc.perform(get("/api/metrics")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isMap())
                .andExpect(jsonPath("$.totalProducts").exists());
    }

    @Test
    @DisplayName("Получение метрик возвращает корректную структуру данных при наличии прав админа")
    void getMetricsCorrectStructWhenUserIsAdminTest() throws Exception {
        when(userService.isAdmin()).thenReturn(true);
        when(productService.getSystemMetrics()).thenReturn(createSampleMetrics());

        mockMvc.perform(get("/api/metrics")
                        .contentType(MediaType.APPLICATION_JSON))

                .andExpect(jsonPath("$.totalProducts").exists())
                .andExpect(jsonPath("$.totalRequests").exists())
                .andExpect(jsonPath("$.systemUptime").exists())

                .andExpect(jsonPath("$.productCacheSize").exists())
                .andExpect(jsonPath("$.searchCacheSize").exists())
                .andExpect(jsonPath("$.cacheHitRate").exists())

                .andExpect(jsonPath("$.requestCounts").exists())
                .andExpect(jsonPath("$.performance").exists())
                .andExpect(jsonPath("$.requestCounts.GET_ALL_REQ").exists())
                .andExpect(jsonPath("$.performance.GET_ALL_REQ_avg").exists());
    }

    @Test
    @DisplayName("Получение метрик возвращает 500 Internal Server Error при исключении в сервисе")
    void getMetricsThrowsExceptionTest() throws Exception {
        when(userService.isAdmin()).thenReturn(true);
        when(productService.getSystemMetrics()).thenThrow(new RuntimeException("Metrics unavailable"));

        mockMvc.perform(get("/api/metrics")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isInternalServerError());
    }

    @Test
    @DisplayName("Получение метрик возвращает пустой объект, если сервис возвращает пустую мапу")
    void getMetricsWhenNoMetricsAvailableTest() throws Exception {
        when(userService.isAdmin()).thenReturn(true);
        when(productService.getSystemMetrics()).thenReturn(Map.of());

        mockMvc.perform(get("/api/metrics")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    private Map<String, Object> createSampleMetrics() {
        Map<String, Long> requestCounts = new HashMap<>();
        requestCounts.put("GET_ALL_REQ", 100L);
        requestCounts.put("SEARCH_REQ", 50L);
        requestCounts.put("ADD_REQ", 5L);

        Map<String, Object> performance = new HashMap<>();
        performance.put("GET_ALL_REQ_avg", 12.5);
        performance.put("GET_ALL_REQ_max", 45L);
        performance.put("GET_ALL_REQ_min", 2L);
        performance.put("GET_ALL_REQ_count", 100L);

        Map<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("totalProducts", 150);
        metrics.put("totalRequests", 200L);
        metrics.put("systemUptime", "0h 5m 30s");
        metrics.put("productCacheSize", 50L);
        metrics.put("searchCacheSize", 30L);
        metrics.put("cacheHitRate", 75.0);
        metrics.put("requestCounts", requestCounts);
        metrics.put("performance", performance);
        return metrics;
    }
}