package com.example.javademo.partnersync;

import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = PartnerSyncController.class)
public class PartnerSyncExceptionHandler {
    @ExceptionHandler(PartnerSyncException.class)
    public ResponseEntity<Map<String, String>> handle(PartnerSyncException exception) {
        return ResponseEntity.badRequest().body(Map.of("error", exception.getMessage()));
    }
}
