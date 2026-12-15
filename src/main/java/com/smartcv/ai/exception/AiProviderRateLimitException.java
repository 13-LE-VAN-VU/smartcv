package com.smartcv.ai.exception;

/** Indicates that the AI provider rejected a request due to a rate limit. */
public class AiProviderRateLimitException extends AiProviderException {

    public AiProviderRateLimitException(String message) {
        super(message);
    }
}
