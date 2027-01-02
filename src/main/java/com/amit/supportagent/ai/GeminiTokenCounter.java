
package com.amit.supportagent.ai;

import com.amit.supportagent.exception.AiServiceException;
import com.google.genai.Client;
import com.google.genai.types.CountTokensResponse;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class GeminiTokenCounter {

    private final Client client;
    private final String model;

    public GeminiTokenCounter(
            @Value("${spring.ai.google.genai.api-key}") String apiKey,
            @Value("${spring.ai.google.genai.chat.model}") String model) {

        this.client = Client.builder()
                .apiKey(apiKey)
                .build();

        this.model = model;
    }

    public int countTokens(String prompt) {

        try {
            CountTokensResponse response =
                    client.models.countTokens(model, prompt, null);

            return response.totalTokens()
                    .orElseThrow(() ->
                            new IllegalStateException(
                                    "Gemini did not return a token count."
                            )
                    );

        } catch (Exception ex) {
            throw new AiServiceException(
                    "Unable to count prompt tokens.",
                    ex
            );
        }
    }

    @PreDestroy
    public void close() {
        client.close();
    }
}
