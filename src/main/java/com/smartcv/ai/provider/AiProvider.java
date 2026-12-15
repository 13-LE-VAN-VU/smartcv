package com.smartcv.ai.provider;

public interface AiProvider {

    /**
     * Gửi prompt đến AI Provider và nhận nội dung phản hồi.
     */
    String generateText(String prompt);
}
