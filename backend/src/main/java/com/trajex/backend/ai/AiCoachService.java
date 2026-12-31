package com.trajex.backend.ai;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
public class AiCoachService {

    // ==================================================
    // Dependencies
    // ==================================================

    private final RestClient geminiRestClient;

    private final AiConfig.AiProperties aiProperties;

    private final AiContextService aiContextService;

    private final AiPromptService aiPromptService;

    private final ObjectMapper objectMapper;

    // ==================================================
    // Constructor injection
    // ==================================================

    public AiCoachService(

            @Qualifier("geminiRestClient")
            RestClient geminiRestClient,

            AiConfig.AiProperties aiProperties,

            AiContextService aiContextService,

            AiPromptService aiPromptService,

            ObjectMapper objectMapper) {

        this.geminiRestClient = geminiRestClient;

        this.aiProperties = aiProperties;

        this.aiContextService = aiContextService;

        this.aiPromptService = aiPromptService;

        this.objectMapper = objectMapper;
    }

    // ==================================================
    // 1. Generate personalized AI coach response
    // ==================================================

    public AiCoachResponse askCoach(
            Long userId,
            AiCoachRequest request) {

        validateUserId(userId);

        validateAiAvailability();

        validateRequest(request);

        // Retrieve personalized student context

        AiContextService.AiContext context =
                aiContextService.buildContext(
                        userId
                );

        // Generate system instruction and user prompt

        AiPromptService.AiPrompt prompt =
                aiPromptService.buildPrompt(
                        request,
                        context
                );

        // Prepare Gemini API request

        Map<String, Object> requestBody =
                buildGeminiRequest(
                        prompt
                );

        // Send request to Gemini

        String geminiResponse =
                sendGeminiRequest(
                        requestBody
                );

        // Extract generated JSON content

        String generatedContent =
                extractGeneratedContent(
                        geminiResponse
                );

        // Convert generated content into response DTO

        return buildCoachResponse(
                generatedContent,
                context
        );
    }

    // ==================================================
    // 2. Build Gemini API request
    // ==================================================

    private Map<String, Object> buildGeminiRequest(
            AiPromptService.AiPrompt prompt) {

        Map<String, Object> requestBody =
                new LinkedHashMap<>();

        // System instruction

        Map<String, Object> systemInstruction =
                Map.of(
                        "parts",
                        List.of(
                                Map.of(
                                        "text",
                                        prompt.systemInstruction()
                                )
                        )
                );

        // User message and personalized context

        Map<String, Object> userContent =
                Map.of(
                        "role",
                        "user",

                        "parts",
                        List.of(
                                Map.of(
                                        "text",
                                        prompt.userPrompt()
                                )
                        )
                );

        // Model generation configuration

        Map<String, Object> generationConfig =
                new LinkedHashMap<>();

        generationConfig.put(
                "maxOutputTokens",
                aiProperties.gemini().maxOutputTokens()
        );

        generationConfig.put(
                "candidateCount",
                1
        );

        generationConfig.put(
                "responseMimeType",
                "application/json"
        );

        generationConfig.put(
                "responseSchema",
                buildResponseSchema()
        );

        requestBody.put(
                "systemInstruction",
                systemInstruction
        );

        requestBody.put(
                "contents",
                List.of(userContent)
        );

        requestBody.put(
                "generationConfig",
                generationConfig
        );

        return requestBody;
    }

    // ==================================================
    // 3. Build structured JSON response schema
    // ==================================================

    private Map<String, Object> buildResponseSchema() {

        Map<String, Object> replySchema =
                Map.of(
                        "type",
                        "STRING",
                        "description",
                        "Complete response to the student's question"
                );

        Map<String, Object> recommendationsSchema =
                Map.of(
                        "type",
                        "ARRAY",

                        "items",
                        Map.of(
                                "type",
                                "STRING"
                        ),

                        "maxItems",
                        aiProperties.coach()
                                .maxRecommendations()
                );

        Map<String, Object> suggestedQuestionsSchema =
                Map.of(
                        "type",
                        "ARRAY",

                        "items",
                        Map.of(
                                "type",
                                "STRING"
                        ),

                        "maxItems",
                        aiProperties.coach()
                                .maxSuggestedQuestions()
                );

        Map<String, Object> properties =
                new LinkedHashMap<>();

        properties.put(
                "reply",
                replySchema
        );

        properties.put(
                "recommendations",
                recommendationsSchema
        );

        properties.put(
                "suggestedQuestions",
                suggestedQuestionsSchema
        );

        Map<String, Object> schema =
                new LinkedHashMap<>();

        schema.put(
                "type",
                "OBJECT"
        );

        schema.put(
                "properties",
                properties
        );

        schema.put(
                "required",
                List.of(
                        "reply",
                        "recommendations",
                        "suggestedQuestions"
                )
        );

        return schema;
    }

    // ==================================================
    // 4. Send request to Gemini REST API
    // ==================================================

    private String sendGeminiRequest(
            Map<String, Object> requestBody) {

        AiConfig.GeminiProperties gemini =
                aiProperties.gemini();

        try {

            String response = geminiRestClient

                    .post()

                    .uri(
                            "/{version}/models/{model}:generateContent",
                            gemini.apiVersion(),
                            gemini.model()
                    )

                    .body(requestBody)

                    .retrieve()

                    .body(String.class);

            if (response == null || response.isBlank()) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "AI provider returned an empty response"
                );
            }

            return response;

        } catch (RestClientResponseException exception) {

            throw handleGeminiError(
                    exception
            );

        } catch (ResourceAccessException exception) {

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "AI service is temporarily unreachable. "
                            + "Please try again later."
            );

        } catch (RestClientException exception) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unable to communicate with AI service"
            );
        }
    }

    // ==================================================
    // 5. Extract Gemini generated content
    // ==================================================

    private String extractGeneratedContent(
            String response) {

        try {

            JsonNode root =
                    objectMapper.readTree(response);

            if (root == null || !root.isObject()) {

                throw invalidAiResponse();
            }

            // Check whether the prompt was blocked

            JsonNode promptFeedback =
                    root.path("promptFeedback");

            JsonNode blockReason =
                    promptFeedback.path("blockReason");

            if (blockReason.isString()
                    && !blockReason.stringValue().isBlank()
                    && !"BLOCK_REASON_UNSPECIFIED".equals(
                            blockReason.stringValue()
                    )) {

                throw blockedResponse();
            }

            // Retrieve generated candidates

            JsonNode candidates =
                    root.path("candidates");

            if (!candidates.isArray()
                    || candidates.size() == 0) {

                throw invalidAiResponse();
            }

            JsonNode candidate =
                    candidates.get(0);

            JsonNode finishReasonNode =
                    candidate.path("finishReason");

            String finishReason =
                    finishReasonNode.isString()
                            ? finishReasonNode.stringValue()
                            : "";

            // Handle safety-related responses

            if ("SAFETY".equals(finishReason)
                    || "RECITATION".equals(finishReason)
                    || "BLOCKLIST".equals(finishReason)
                    || "PROHIBITED_CONTENT".equals(finishReason)
                    || "SPII".equals(finishReason)) {

                throw blockedResponse();
            }

            // Handle incomplete model responses

            if ("MAX_TOKENS".equals(finishReason)) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "AI response exceeded the output limit. "
                                + "Please ask a shorter question."
                );
            }

            if (!"STOP".equals(finishReason)) {

                throw invalidAiResponse();
            }

            // Extract response parts

            JsonNode parts = candidate
                    .path("content")
                    .path("parts");

            if (!parts.isArray()
                    || parts.size() == 0) {

                throw invalidAiResponse();
            }

            StringBuilder generatedText =
                    new StringBuilder();

            for (JsonNode part : parts) {

                // Exclude model thinking content

                if (part.path("thought")
                        .asBoolean(false)) {

                    continue;
                }

                JsonNode textNode =
                        part.path("text");

                if (textNode.isString()) {

                    generatedText.append(
                            textNode.stringValue()
                    );
                }
            }

            String result =
                    generatedText.toString().strip();

            if (result.isBlank()) {

                throw invalidAiResponse();
            }

            return result;

        } catch (JacksonException exception) {

            throw invalidAiResponse();
        }
    }

    // ==================================================
    // 6. Build final AI coach response
    // ==================================================

    private AiCoachResponse buildCoachResponse(
            String generatedContent,
            AiContextService.AiContext context) {

        try {

            JsonNode content =
                    objectMapper.readTree(
                            generatedContent
                    );

            if (content == null || !content.isObject()) {

                throw invalidAiResponse();
            }

            // Extract AI reply

            JsonNode replyNode =
                    content.path("reply");

            if (!replyNode.isString()) {

                throw invalidAiResponse();
            }

            String reply =
                    replyNode.stringValue().strip();

            if (reply.isBlank()) {

                throw invalidAiResponse();
            }

            // Extract recommendations

            List<String> recommendations =
                    extractStringList(
                            content.path("recommendations"),
                            aiProperties.coach()
                                    .maxRecommendations()
                    );

            // Extract suggested follow-up questions

            List<String> suggestedQuestions =
                    extractStringList(
                            content.path("suggestedQuestions"),
                            aiProperties.coach()
                                    .maxSuggestedQuestions()
                    );

            return new AiCoachResponse(
                    reply,

                    context.jobRoleName(),

                    recommendations,

                    suggestedQuestions,

                    context.personalized(),

                    Instant.now()
            );

        } catch (JacksonException exception) {

            throw invalidAiResponse();
        }
    }

    // ==================================================
    // 7. Extract and validate string arrays
    // ==================================================

    private List<String> extractStringList(
            JsonNode node,
            int maximumItems) {

        if (!node.isArray()) {

            throw invalidAiResponse();
        }

        List<String> values =
                new ArrayList<>();

        for (JsonNode item : node) {

            if (values.size() >= maximumItems) {
                break;
            }

            if (!item.isString()) {

                throw invalidAiResponse();
            }

            String value =
                    item.stringValue().strip();

            if (value.isBlank()) {
                continue;
            }

            // Prevent duplicate recommendations

            if (!values.contains(value)) {

                values.add(value);
            }
        }

        return List.copyOf(values);
    }

    // ==================================================
    // 8. Handle Gemini API errors
    // ==================================================

    private ResponseStatusException handleGeminiError(
            RestClientResponseException exception) {

        int status = exception
                .getStatusCode()
                .value();

        return switch (status) {

            case 400 -> new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "AI provider rejected the request. "
                            + "Check AI configuration."
            );

            case 401, 403 -> new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "AI service authentication failed"
            );

            case 404 -> new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Configured AI model is unavailable"
            );

            case 408, 504 -> new ResponseStatusException(
                    HttpStatus.GATEWAY_TIMEOUT,
                    "AI service request timed out"
            );

            case 429 -> new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "AI usage limit reached. "
                            + "Please try again later."
            );

            case 500, 502, 503 -> new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "AI service is temporarily unavailable"
            );

            default -> new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unable to generate an AI response"
            );
        };
    }

    // ==================================================
    // 9. Validate AI availability
    // ==================================================

    private void validateAiAvailability() {

        if (!aiProperties.coach().enabled()) {

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "AI coach is currently disabled"
            );
        }

        String apiKey =
                aiProperties.gemini().apiKey();

        if (apiKey == null || apiKey.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "AI service is not configured"
            );
        }
    }

    // ==================================================
    // 10. Validate AI request
    // ==================================================

    private void validateRequest(
            AiCoachRequest request) {

        if (request == null
                || request.message() == null
                || request.message().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Message is required"
            );
        }

        int maxLength = aiProperties
                .coach()
                .maxMessageLength();

        if (request.message().length() > maxLength) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Message must not exceed "
                            + maxLength
                            + " characters"
            );
        }
    }

    // ==================================================
    // 11. Validate authenticated user ID
    // ==================================================

    private void validateUserId(Long userId) {

        if (userId == null || userId <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication required"
            );
        }
    }

    // ==================================================
    // 12. Invalid AI response exception
    // ==================================================

    private ResponseStatusException invalidAiResponse() {

        return new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                "AI service returned an invalid response. "
                        + "Please try again."
        );
    }

    // ==================================================
    // 13. Blocked AI response exception
    // ==================================================

    private ResponseStatusException blockedResponse() {

        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Unable to answer this request. "
                        + "Please rephrase your question."
        );
    }
}