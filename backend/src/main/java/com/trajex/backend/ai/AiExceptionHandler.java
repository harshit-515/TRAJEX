package com.trajex.backend.ai;

import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice(
        assignableTypes = AiCoachController.class
)
public class AiExceptionHandler {

    private static final Logger logger =
            LoggerFactory.getLogger(
                    AiExceptionHandler.class
            );

    // ==================================================
    // 1. Handle AI rate limit exceptions
    // ==================================================

    @ExceptionHandler(
            AiRateLimitService.AiRateLimitException.class
    )
    public ResponseEntity<AiErrorResponse>
            handleRateLimitException(
                    AiRateLimitService.AiRateLimitException
                            exception) {

        AiErrorResponse response =
                new AiErrorResponse(
                        Instant.now(),
                        429,
                        "Too Many Requests",
                        exception.getMessage(),
                        exception.getRetryAfterSeconds()
                );

        return ResponseEntity
                .status(HttpStatus.TOO_MANY_REQUESTS)

                .header(
                        HttpHeaders.RETRY_AFTER,
                        String.valueOf(
                                exception.getRetryAfterSeconds()
                        )
                )

                .cacheControl(CacheControl.noStore())

                .body(response);
    }

    // ==================================================
    // 2. Handle request validation errors
    // ==================================================

    @ExceptionHandler(
            MethodArgumentNotValidException.class
    )
    public ResponseEntity<AiErrorResponse>
            handleValidationException(
                    MethodArgumentNotValidException
                            exception) {

        String message = exception
                .getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> error.getDefaultMessage())
                .filter(value -> value != null)
                .findFirst()
                .orElse("Invalid AI request");

        return buildErrorResponse(
                HttpStatus.BAD_REQUEST,
                message
        );
    }

    // ==================================================
    // 3. Handle invalid JSON request bodies
    // ==================================================

    @ExceptionHandler(
            HttpMessageNotReadableException.class
    )
    public ResponseEntity<AiErrorResponse>
            handleInvalidJson(
                    HttpMessageNotReadableException
                            exception) {

        return buildErrorResponse(
                HttpStatus.BAD_REQUEST,
                "Invalid or missing JSON request body"
        );
    }

    // ==================================================
    // 4. Handle AI service exceptions
    // ==================================================

    @ExceptionHandler(
            ResponseStatusException.class
    )
    public ResponseEntity<AiErrorResponse>
            handleResponseStatusException(
                    ResponseStatusException exception) {

        HttpStatus status = HttpStatus.resolve(
                exception.getStatusCode().value()
        );

        if (status == null) {

            status = HttpStatus.INTERNAL_SERVER_ERROR;
        }

        String message = switch (status) {

            case BAD_REQUEST ->
                    "Invalid AI request or unavailable response. "
                            + "Please check your message.";

            case UNAUTHORIZED ->
                    "Authentication required";

            case FORBIDDEN ->
                    "Access denied";

            case NOT_FOUND ->
                    "Requested information was not found";

            case CONFLICT ->
                    "Unable to process the current request";

            case TOO_MANY_REQUESTS ->
                    "AI provider usage limit reached. "
                            + "Please try again later.";

            case BAD_GATEWAY ->
                    "AI provider returned an invalid response";

            case SERVICE_UNAVAILABLE ->
                    "AI service is temporarily unavailable";

            case GATEWAY_TIMEOUT ->
                    "AI service request timed out";

            default ->
                    "Unable to process the AI request";
        };

        return buildErrorResponse(
                status,
                message
        );
    }

    // ==================================================
    // 5. Handle unexpected exceptions
    // ==================================================

    @ExceptionHandler(Exception.class)
    public ResponseEntity<AiErrorResponse>
            handleUnexpectedException(
                    Exception exception) {

        logger.error(
                "Unexpected AI service exception of type {}",
                exception.getClass().getName()
        );

        return buildErrorResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected error occurred. "
                        + "Please try again later."
        );
    }

    // ==================================================
    // 6. Build standardized error response
    // ==================================================

    private ResponseEntity<AiErrorResponse>
            buildErrorResponse(
                    HttpStatus status,
                    String message) {

        AiErrorResponse response =
                new AiErrorResponse(
                        Instant.now(),
                        status.value(),
                        status.getReasonPhrase(),
                        message,
                        null
                );

        return ResponseEntity
                .status(status)
                .cacheControl(CacheControl.noStore())
                .body(response);
    }

    // ==================================================
    // 7. AI error response DTO
    // ==================================================

    public record AiErrorResponse(

            Instant timestamp,

            int status,

            String error,

            String message,

            Long retryAfterSeconds

    ) {
    }
}