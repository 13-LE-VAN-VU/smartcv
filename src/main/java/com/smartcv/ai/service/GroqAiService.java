package com.smartcv.ai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import com.smartcv.ai.config.GroqProperties;
import com.smartcv.ai.exception.AiProviderException;
import com.smartcv.ai.exception.AiProviderNotConfiguredException;
import com.smartcv.ai.exception.AiProviderRateLimitException;
import com.smartcv.ai.provider.AiProvider;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Service
public class GroqAiService implements AiProvider {

    private static final Logger log =
            LoggerFactory.getLogger(GroqAiService.class);

    private final GroqProperties properties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public GroqAiService(
            GroqProperties properties,
            ObjectMapper objectMapper
    ) {
        this.properties = properties;
        this.objectMapper = objectMapper;

        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(
                        properties.getConnectTimeoutSeconds()
                ))
                .build();
    }

    @Override
    public String generateText(String prompt) {

        if (prompt == null || prompt.isBlank()) {
            throw new IllegalArgumentException(
                    "Groq prompt must not be blank."
            );
        }

        if (!properties.isEnabled()) {
            throw new AiProviderNotConfiguredException(
                    "Groq is disabled. "
                            + "Set SMARTCV_AI_GROQ_ENABLED=true."
            );
        }

        if (properties.getApiKey() == null
                || properties.getApiKey().isBlank()) {

            throw new AiProviderNotConfiguredException(
                    "Groq API key is missing."
            );
        }

        try {
            String requestBody = buildRequestBody(prompt);

            String endpoint = properties.getBaseUrl()
                    .replaceAll("/+$", "")
                    + "/chat/completions";

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint))
                    .timeout(Duration.ofSeconds(
                            properties.getRequestTimeoutSeconds()
                    ))
                    .header(
                            "Authorization",
                            "Bearer " + properties.getApiKey()
                    )
                    .header(
                            "Content-Type",
                            "application/json"
                    )
                    .POST(HttpRequest.BodyPublishers.ofString(
                            requestBody
                    ))
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            int statusCode = response.statusCode();

            if (statusCode == 429) {
                String retryAfter = header(response, "retry-after");
                String remainingTokens = header(
                        response,
                        "x-ratelimit-remaining-tokens"
                );
                String resetTokens = header(
                        response,
                        "x-ratelimit-reset-tokens"
                );

                log.warn(
                        "[GROQ-RATE-LIMIT] analysisId={}, taskType={}, "
                                + "status=429, retryAfter={}, "
                                + "remainingTokens={}, resetTokens={}",
                        mdcValue("analysisId"),
                        mdcValue("taskType"),
                        safeValue(retryAfter),
                        safeValue(remainingTokens),
                        safeValue(resetTokens)
                );

                throw new AiProviderRateLimitException(
                        "Groq rate limit exceeded (HTTP 429). "
                                + "retryAfter=" + safeValue(retryAfter)
                                + ", resetTokens=" + safeValue(resetTokens)
                );
            }

            if (statusCode < 200 || statusCode >= 300) {
                log.warn(
                        "[GROQ-HTTP-ERROR] analysisId={}, taskType={}, "
                                + "status={}",
                        mdcValue("analysisId"),
                        mdcValue("taskType"),
                        statusCode
                );

                throw new AiProviderException(
                        "Groq API returned HTTP "
                                + statusCode
                                + ": "
                                + extractErrorMessage(response.body())
                );
            }

            logUsage(response);
            return extractGeneratedText(response.body());

        } catch (AiProviderException exception) {

            throw exception;

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            throw new AiProviderException(
                    "Groq request was interrupted.",
                    exception
            );

        } catch (IOException
                 | IllegalArgumentException exception) {

            throw new AiProviderException(
                    "Groq request failed: "
                            + exception.getMessage(),
                    exception
            );
        }
    }

    /**
     * Ghi nhận token usage và rate-limit metadata, không ghi prompt/CV/JD/API key.
     */
    private void logUsage(HttpResponse<String> response) {

        String promptTokens = "unknown";
        String completionTokens = "unknown";
        String totalTokens = "unknown";
        String cachedTokens = "unknown";
        String rateLimitedTokens = "unknown";
        String reasoningTokens = "unknown";
        String requestId = "unknown";

        try {
            JsonNode root = objectMapper.readTree(response.body());
            JsonNode usage = root.path("usage");

            promptTokens = numericValue(usage, "prompt_tokens");
            completionTokens = numericValue(usage, "completion_tokens");
            totalTokens = numericValue(usage, "total_tokens");
            cachedTokens = numericValue(
                    usage.path("prompt_tokens_details"),
                    "cached_tokens"
            );
            rateLimitedTokens = calculateRateLimitedTokens(
                    totalTokens,
                    cachedTokens
            );
            reasoningTokens = numericValue(
                    usage.path("completion_tokens_details"),
                    "reasoning_tokens"
            );

            JsonNode groq = root.path("x_groq");
            if (groq.hasNonNull("id")) {
                requestId = groq.get("id").asText();
            }
        } catch (IOException exception) {
            log.debug(
                    "[GROQ-USAGE] Unable to parse usage metadata: {}",
                    exception.getMessage()
            );
        }

        log.info(
                "[GROQ-USAGE] analysisId={}, taskType={}, model={}, "
                        + "requestId={}, status={}, promptTokens={}, "
                        + "completionTokens={}, totalTokens={}, "
                        + "cachedTokens={}, estimatedRateLimitedTokens={}, "
                        + "reasoningTokens={}, limitTokens={}, "
                        + "remainingTokens={}, resetTokens={}, "
                        + "limitRequestsRpd={}, remainingRequestsRpd={}, "
                        + "resetRequestsRpd={}",
                mdcValue("analysisId"),
                mdcValue("taskType"),
                properties.getModel(),
                requestId,
                response.statusCode(),
                promptTokens,
                completionTokens,
                totalTokens,
                cachedTokens,
                rateLimitedTokens,
                reasoningTokens,
                safeValue(header(response, "x-ratelimit-limit-tokens")),
                safeValue(header(response, "x-ratelimit-remaining-tokens")),
                safeValue(header(response, "x-ratelimit-reset-tokens")),
                safeValue(header(response, "x-ratelimit-limit-requests")),
                safeValue(header(response, "x-ratelimit-remaining-requests")),
                safeValue(header(response, "x-ratelimit-reset-requests"))
        );
    }

    /** Cached prompt tokens are excluded from Groq rate-limit consumption. */
    private String calculateRateLimitedTokens(
            String totalTokens,
            String cachedTokens
    ) {
        try {
            long total = Long.parseLong(totalTokens);
            long cached = Long.parseLong(cachedTokens);
            return Long.toString(Math.max(0L, total - cached));
        } catch (NumberFormatException exception) {
            return "unknown";
        }
    }

    private String numericValue(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value != null && value.isNumber()
                ? value.asText()
                : "unknown";
    }

    private String header(HttpResponse<?> response, String name) {
        return response.headers()
                .firstValue(name)
                .orElse(null);
    }

    private String mdcValue(String key) {
        String value = MDC.get(key);
        return value == null || value.isBlank() ? "-" : value;
    }

    private String safeValue(String value) {
        return value == null || value.isBlank() ? "unknown" : value;
    }

    private String buildRequestBody(String prompt)
            throws IOException {

        ObjectNode root = objectMapper.createObjectNode();

        root.put("model", properties.getModel());

        root.put(
                "max_completion_tokens",
                properties.getMaxCompletionTokens()
        );

        root.put(
                "reasoning_effort",
                properties.getReasoningEffort()
        );

        // Chỉ yêu cầu nội dung kết quả, không lấy reasoning riêng.
        root.put("include_reasoning", false);

        ArrayNode messages = root.putArray("messages");

        ObjectNode userMessage = messages.addObject();

        userMessage.put("role", "user");
        userMessage.put("content", prompt);

        // Các Task Handler yêu cầu kết quả JSON.
        ObjectNode responseFormat =
                root.putObject("response_format");

        responseFormat.put("type", "json_object");

        return objectMapper.writeValueAsString(root);
    }

    private String extractGeneratedText(String responseBody)
            throws IOException {

        JsonNode root = objectMapper.readTree(responseBody);

        JsonNode choices = root.get("choices");

        if (choices == null
                || !choices.isArray()
                || choices.isEmpty()) {

            throw new AiProviderException(
                    "Groq returned no completion choices."
            );
        }

        JsonNode choice = choices.get(0);

        if (choice == null || !choice.isObject()) {
            throw new AiProviderException(
                    "Groq returned an invalid completion choice."
            );
        }

        // Phát hiện trường hợp kết quả bị cắt do hết token.
        JsonNode finishReason = choice.get("finish_reason");

        if (finishReason != null
                && "length".equals(finishReason.asText())) {

            throw new AiProviderException(
                    "Groq response was truncated because "
                            + "max_completion_tokens was reached."
            );
        }

        JsonNode message = choice.get("message");

        if (message == null || !message.isObject()) {
            throw new AiProviderException(
                    "Groq returned an invalid message."
            );
        }

        JsonNode content = message.get("content");

        if (content == null
                || !content.isTextual()
                || content.asText().isBlank()) {

            throw new AiProviderException(
                    "Groq returned an empty response."
            );
        }

        return content.asText();
    }

    private String extractErrorMessage(String responseBody) {

        if (responseBody == null || responseBody.isBlank()) {
            return "Empty error response.";
        }

        try {
            JsonNode root = objectMapper.readTree(responseBody);

            JsonNode error = root.get("error");

            if (error != null && error.isObject()) {

                JsonNode message = error.get("message");

                if (message != null && message.isTextual()) {
                    return message.asText();
                }
            }

        } catch (IOException ignored) {
            // Giữ thông báo HTTP nếu response không phải JSON.
        }

        // Giới hạn nội dung lỗi để tránh log quá dài.
        return responseBody.substring(
                0,
                Math.min(responseBody.length(), 500)
        );
    }
}
