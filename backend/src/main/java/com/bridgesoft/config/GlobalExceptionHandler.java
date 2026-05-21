package com.bridgesoft.config;

import com.bridgesoft.dto.AiChatResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.util.HashMap;
import java.util.Map;

@ControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(Exception.class)
    public ResponseEntity<?> handleAllExceptions(Exception ex, HttpServletRequest request) {
        logger.error("[GlobalExceptionHandler] Unhandled exception: method={}, uri={}",
            request != null ? request.getMethod() : null,
            request != null ? request.getRequestURI() : null,
            ex);

        if (request != null && request.getRequestURI() != null && request.getRequestURI().startsWith("/api/ai/chat")) {
            AiChatResponse response = new AiChatResponse("AI governance request failed: " + safeMessage(ex));
            response.setStatus("ERROR");
            response.setRiskLevel("HIGH");
            response.setErrorCode("GLOBAL_AI_ERROR");
            response.setErrorDetails(Map.of(
                "exception", ex.getClass().getName(),
                "message", safeMessage(ex)
            ));
            return ResponseEntity.ok(response);
        }

        Map<String, String> response = new HashMap<>();
        response.put("error", safeMessage(ex));
        response.put("status", "error");
        return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    private String safeMessage(Exception ex) {
        return ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
    }
}
