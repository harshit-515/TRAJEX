package com.trajex.backend.ai;

import java.net.http.HttpClient;
import java.time.Duration;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(
        AiConfig.AiProperties.class
)
public class AiConfig {

    // ==================================================
    // 1. Gemini REST Client Configuration
    // ==================================================

    @Bean(name = "geminiRestClient")
    public RestClient geminiRestClient(
            AiProperties properties) {

        GeminiProperties gemini = properties.gemini();

        HttpClient httpClient = HttpClient.newBuilder()

                .connectTimeout(
                        Duration.ofMillis(
                                gemini.connectTimeout()
                        )
                )

                .followRedirects(
                        HttpClient.Redirect.NEVER
                )

                .build();

        JdkClientHttpRequestFactory requestFactory =
                new JdkClientHttpRequestFactory(
                        httpClient
                );

        requestFactory.setReadTimeout(
                Duration.ofMillis(
                        gemini.readTimeout()
                )
        );

        return RestClient.builder()

                .baseUrl(gemini.baseUrl())

                .requestFactory(requestFactory)

                .defaultHeader(
                        HttpHeaders.CONTENT_TYPE,
                        MediaType.APPLICATION_JSON_VALUE
                )

                .defaultHeader(
                        HttpHeaders.ACCEPT,
                        MediaType.APPLICATION_JSON_VALUE
                )

                .defaultHeader(
                        "x-goog-api-key",
                        gemini.apiKey()
                )

                .build();
    }

    // ==================================================
    // 2. Main AI Configuration Properties
    // ==================================================

    @Validated
    @ConfigurationProperties(prefix = "app.ai")
    public record AiProperties(

            @NotNull
            @Valid
            GeminiProperties gemini,

            @NotNull
            @Valid
            CoachProperties coach,

            @NotNull
            @Valid
            RateLimitProperties rateLimit

    ) {
    }

    // ==================================================
    // 3. Gemini API Properties
    // ==================================================

    public record GeminiProperties(

            @NotBlank
            String apiKey,

            @NotBlank
            @Pattern(
                    regexp = "https://generativelanguage\\.googleapis\\.com",
                    message = "Invalid Gemini API base URL"
            )
            String baseUrl,

            @NotBlank
            String model,

            @NotBlank
            String apiVersion,

            @Min(1)
            @Max(65536)
            int maxOutputTokens,

            @Min(1000)
            @Max(120000)
            int connectTimeout,

            @Min(1000)
            @Max(300000)
            int readTimeout

    ) {

        // Prevent API key exposure through toString()

        @Override
        public String toString() {

            return "GeminiProperties["
                    + "apiKey=REDACTED, "
                    + "baseUrl=" + baseUrl
                    + ", model=" + model
                    + ", apiVersion=" + apiVersion
                    + ", maxOutputTokens=" + maxOutputTokens
                    + ", connectTimeout=" + connectTimeout
                    + ", readTimeout=" + readTimeout
                    + "]";
        }
    }

    // ==================================================
    // 4. AI Coach Properties
    // ==================================================

    public record CoachProperties(

            boolean enabled,

            @Min(1)
            @Max(2000)
            int maxMessageLength,

            @Min(1)
            @Max(20)
            int maxRecommendations,

            @Min(1)
            @Max(10)
            int maxSuggestedQuestions

    ) {
    }

    // ==================================================
    // 5. AI Rate Limiting Properties
    // ==================================================

    public record RateLimitProperties(

            @Min(1)
            int requestsPerMinute,

            @Min(1)
            int requestsPerDay

    ) {
    }
}