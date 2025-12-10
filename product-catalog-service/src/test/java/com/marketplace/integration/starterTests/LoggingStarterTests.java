package com.marketplace.integration.starterTests;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.marketplace.logging.annotation.LogExecutionTime;
import com.marketplace.logging.autoconfigure.LoggingAutoConfiguration;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

import java.util.List;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(classes = {
        LoggingStarterTests.TestConfig.class,
        LoggingAutoConfiguration.class
})
@EnableAspectJAutoProxy
@DisplayName("Интеграционные тесты для marketplace-logging-starter")
class LoggingStarterTests {

    private ListAppender<ILoggingEvent> listAppender;

    @Autowired
    TestService testService;

    @BeforeEach
    void setUp() {
        Logger aspectLogger = (Logger) LoggerFactory.getLogger("com.marketplace.logging.aspect.LoggingAspect");
        listAppender = new ListAppender<>();
        listAppender.start();
        aspectLogger.addAppender(listAppender);
    }

    @AfterEach
    void tearDown() {
        listAppender.stop();
    }

    @Test
    @DisplayName("Метод с @LogExecutionTime логирует время выполнения при успешном завершении")
    void logsExecutionTimeOnSuccessTest() {
        testService.successfulMethod();

        List<String> logMessages = getLogMessages();

        SoftAssertions softly = new SoftAssertions();

        softly.assertThat(logMessages)
                .as("Должно быть сообщение о начале выполнения")
                .anyMatch(msg -> msg.contains("Начало выполнения метода: TestService.successfulMethod"));

        softly.assertThat(logMessages)
                .as("Должно быть сообщение об успешном завершении с временем выполнения")
                .anyMatch(msg ->
                        msg.matches(".*✅ Метод TestService\\.successfulMethod успешно выполнен за \\d+ мс"));

        softly.assertAll();
    }

    @Test
    @DisplayName("Метод с @LogExecutionTime логирует ошибку при исключении")
    void logsExecutionTimeOnExceptionTest() {
        RuntimeException exception = org.junit.jupiter.api.Assertions.assertThrows(
                RuntimeException.class,
                () -> testService.failingMethod()
        );

        assertThat(exception).hasMessage("Что-то пошло не так!");

        List<String> logMessages = getLogMessages();

        SoftAssertions softly = new SoftAssertions();

        softly.assertThat(logMessages)
                .as("Должно быть сообщение о начале выполнения")
                .anyMatch(msg -> msg.contains("Начало выполнения метода: TestService.failingMethod"));

        softly.assertThat(logMessages)
                .as("Должно быть сообщение об ошибке с временем выполнения")
                .anyMatch(msg -> msg.matches(
                        ".*❌ Метод TestService\\.failingMethod завершился с ошибкой через \\d+ мс: Что-то пошло не так!"));

        softly.assertThat(logMessages)
                .as("Должно быть сообщение от @AfterThrowing аспекта")
                .anyMatch(msg -> msg.contains(
                        "Выполнение метода с аннотацией @LogExecutionTime завершилось исключением: Что-то пошло не так!"));

        softly.assertAll();
    }

    @Test
    @DisplayName("Метод без @LogExecutionTime НЕ вызывает логирование через аспект")
    void nonAnnotatedMethodTest() {
        testService.quietMethod();

        List<String> logMessages = getLogMessages();

        assertThat(logMessages).noneMatch(msg ->
                msg.contains("TestService.quietMethod") &&
                        (msg.contains("Начало выполнения") || msg.contains("успешно выполнен"))
        );
    }

    private List<String> getLogMessages() {
        return listAppender.list.stream()
                .map(ILoggingEvent::getFormattedMessage)
                .collect(Collectors.toList());
    }

    static class TestService {

        @LogExecutionTime
        public void successfulMethod() {
            try {
                Thread.sleep(10);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        @LogExecutionTime
        public void failingMethod() {
            throw new RuntimeException("Что-то пошло не так!");
        }

        public void quietMethod() {
        }
    }

    @Configuration
    @EnableAspectJAutoProxy
    static class TestConfig {
        @Bean
        public TestService testService() {
            return new TestService();
        }
    }
}