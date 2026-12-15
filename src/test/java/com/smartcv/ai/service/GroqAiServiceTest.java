package com.smartcv.ai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.smartcv.ai.config.GroqProperties;
import com.smartcv.ai.exception.AiProviderException;
import com.smartcv.ai.exception.AiProviderNotConfiguredException;
import com.smartcv.ai.exception.AiProviderRateLimitException;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GroqAiServiceTest {

    @Mock
    private GroqProperties properties;

    private ObjectMapper objectMapper;
    private GroqAiService groqAiService;

    private HttpServer server;

    private final AtomicReference<String> responseBody =
            new AtomicReference<>();

    private final AtomicReference<Integer> responseStatus =
            new AtomicReference<>(200);

    private final AtomicReference<String> receivedRequestBody =
            new AtomicReference<>();

    @BeforeEach
    void setUp() throws IOException {

        objectMapper = new ObjectMapper();

        server = HttpServer.create(
                new InetSocketAddress("localhost", 0),
                0
        );

        server.createContext(
                "/v1/chat/completions",
                exchange -> {

                    String requestBody = new String(
                            exchange.getRequestBody().readAllBytes(),
                            StandardCharsets.UTF_8
                    );

                    receivedRequestBody.set(requestBody);

                    String body = responseBody.get();

                    if (body == null) {
                        body = """
                                {
                                  "choices": [
                                    {
                                      "finish_reason": "stop",
                                      "message": {
                                        "content": "{\\"status\\":\\"ok\\"}"
                                      }
                                    }
                                  ],
                                  "usage": {
                                    "prompt_tokens": 1200,
                                    "completion_tokens": 300,
                                    "total_tokens": 1500,
                                    "prompt_tokens_details": {
                                      "cached_tokens": 200
                                    },
                                    "completion_tokens_details": {
                                      "reasoning_tokens": 80
                                    }
                                  },
                                  "x_groq": {
                                    "id": "req_test_123"
                                  }
                                }
                                """;
                    }

                    byte[] responseBytes = body.getBytes(
                            StandardCharsets.UTF_8
                    );

                    exchange.getResponseHeaders().set(
                            "Content-Type",
                            "application/json"
                    );
                    exchange.getResponseHeaders().set(
                            "x-ratelimit-limit-tokens",
                            "8000"
                    );
                    exchange.getResponseHeaders().set(
                            "x-ratelimit-remaining-tokens",
                            "1200"
                    );
                    exchange.getResponseHeaders().set(
                            "x-ratelimit-reset-tokens",
                            "4.5s"
                    );
                    if (responseStatus.get() == 429) {
                        exchange.getResponseHeaders().set("retry-after", "5");
                    }

                    exchange.sendResponseHeaders(
                            responseStatus.get(),
                            responseBytes.length
                    );

                    exchange.getResponseBody().write(responseBytes);
                    exchange.close();
                }
        );

        server.start();

        // Cấu hình mock dùng chung.
        // Lenient tránh UnnecessaryStubbingException
        // ở những test không sử dụng toàn bộ cấu hình.

        lenient().when(properties.getConnectTimeoutSeconds())
                .thenReturn(5);

        lenient().when(properties.getRequestTimeoutSeconds())
                .thenReturn(10);

        lenient().when(properties.isEnabled())
                .thenReturn(true);

        lenient().when(properties.getApiKey())
                .thenReturn("test-api-key");

        lenient().when(properties.getBaseUrl())
                .thenReturn(
                        "http://localhost:"
                                + server.getAddress().getPort()
                                + "/v1"
                );

        lenient().when(properties.getModel())
                .thenReturn("openai/gpt-oss-120b");

        lenient().when(properties.getMaxCompletionTokens())
                .thenReturn(8192);

        lenient().when(properties.getReasoningEffort())
                .thenReturn("medium");

        groqAiService = new GroqAiService(
                properties,
                objectMapper
        );
    }

    @AfterEach
    void tearDown() {

        if (server != null) {
            server.stop(0);
        }
    }

    // Test 1: Từ chối prompt rỗng.

    @Test
    void shouldRejectBlankPrompt() {

        assertThrows(
                IllegalArgumentException.class,
                () -> groqAiService.generateText(" ")
        );
    }

    // Test 2: Từ chối khi Groq bị tắt.

    @Test
    void shouldRejectWhenGroqIsDisabled() {

        when(properties.isEnabled()).thenReturn(false);

        assertThrows(
                AiProviderNotConfiguredException.class,
                () -> groqAiService.generateText("Test prompt")
        );
    }

    // Test 3: Từ chối khi API Key bị thiếu.

    @Test
    void shouldRejectWhenApiKeyIsMissing() {

        when(properties.getApiKey()).thenReturn(" ");

        assertThrows(
                AiProviderNotConfiguredException.class,
                () -> groqAiService.generateText("Test prompt")
        );
    }

    // Test 4: Gửi request và nhận kết quả thành công.

    @Test
    void shouldGenerateTextSuccessfully() throws Exception {

        String result = groqAiService.generateText(
                "Return a JSON object."
        );

        assertEquals(
                "{\"status\":\"ok\"}",
                result
        );

        JsonNode request = objectMapper.readTree(
                receivedRequestBody.get()
        );

        assertEquals(
                "openai/gpt-oss-120b",
                request.get("model").asText()
        );

        assertEquals(
                8192,
                request.get("max_completion_tokens").asInt()
        );

        assertEquals(
                "medium",
                request.get("reasoning_effort").asText()
        );

        assertFalse(
                request.get("include_reasoning").asBoolean()
        );

        assertEquals(
                "json_object",
                request.get("response_format")
                        .get("type")
                        .asText()
        );

        assertEquals(
                "user",
                request.get("messages")
                        .get(0)
                        .get("role")
                        .asText()
        );

        assertEquals(
                "Return a JSON object.",
                request.get("messages")
                        .get(0)
                        .get("content")
                        .asText()
        );
    }

    // Test 5: Xử lý HTTP 401 khi API Key không hợp lệ.

    @Test
    void shouldThrowExceptionWhenApiReturns401() {

        responseStatus.set(401);

        responseBody.set("""
                {
                  "error": {
                    "message": "Invalid API Key"
                  }
                }
                """);

        AiProviderException exception = assertThrows(
                AiProviderException.class,
                () -> groqAiService.generateText("Test prompt")
        );

        assertTrue(
                exception.getMessage().contains("401")
        );

        assertTrue(
                exception.getMessage().contains("Invalid API Key")
        );
    }

    // Test 6: Từ chối response không có choices.

    @Test
    void shouldRejectResponseWithoutChoices() {

        responseBody.set("""
                {
                  "choices": []
                }
                """);

        assertThrows(
                AiProviderException.class,
                () -> groqAiService.generateText("Test prompt")
        );
    }

    // Test 7: Từ chối response không có content.

    @Test
    void shouldRejectResponseWithoutContent() {

        responseBody.set("""
                {
                  "choices": [
                    {
                      "finish_reason": "stop",
                      "message": {}
                    }
                  ]
                }
                """);

        assertThrows(
                AiProviderException.class,
                () -> groqAiService.generateText("Test prompt")
        );
    }

    // Test 8: Từ chối response bị cắt do hết token.

    @Test
    void shouldRejectResponseWhenCompletionIsTruncated() {

        responseBody.set("""
                {
                  "choices": [
                    {
                      "finish_reason": "length",
                      "message": {
                        "content": "{\\"status\\":"
                      }
                    }
                  ]
                }
                """);

        AiProviderException exception = assertThrows(
                AiProviderException.class,
                () -> groqAiService.generateText("Test prompt")
        );

        assertTrue(
                exception.getMessage().contains("truncated")
        );
    }
    // Test 9: Phân loại riêng HTTP 429 và giữ metadata chờ/reset.

    @Test
    void shouldThrowRateLimitExceptionWhenApiReturns429() {

        responseStatus.set(429);
        responseBody.set("""
                {
                  "error": {
                    "message": "Rate limit reached"
                  }
                }
                """);

        AiProviderRateLimitException exception = assertThrows(
                AiProviderRateLimitException.class,
                () -> groqAiService.generateText("Test prompt")
        );

        assertTrue(exception.getMessage().contains("HTTP 429"));
        assertTrue(exception.getMessage().contains("retryAfter=5"));
        assertTrue(exception.getMessage().contains("resetTokens=4.5s"));
    }

}
