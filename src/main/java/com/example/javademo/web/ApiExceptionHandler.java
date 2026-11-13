package com.example.javademo.web;

import com.example.javademo.diagnosis.PartnerNotFoundException;
import com.example.javademo.diagnosis.PartnerValidationException;
import com.example.javademo.fetch.FetchException;
import com.example.javademo.fetch.InvalidUrlException;
import com.example.javademo.fetch.MaxSizeExceededException;
import com.example.javademo.fetch.SsrfBlockedException;
import com.example.javademo.partner.OrderValidationException;
import com.example.javademo.partnerinfo.PartnerInfoValidationException;
import com.example.javademo.proxy.ProxyUpstreamException;
import com.example.javademo.proxy.UnsupportedProxyTypeException;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/** Maps exceptions raised by the admin endpoints to JSON error bodies. */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(InvalidUrlException.class)
    public ResponseEntity<Map<String, String>> handleInvalidUrl(InvalidUrlException e) {
        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(SsrfBlockedException.class)
    public ResponseEntity<Map<String, String>> handleSsrf(SsrfBlockedException e) {
        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(MaxSizeExceededException.class)
    public ResponseEntity<Map<String, String>> handleMaxSize(MaxSizeExceededException e) {
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(FetchException.class)
    public ResponseEntity<Map<String, String>> handleFetch(FetchException e) {
        log.warn("Fetch failed: {}", e.getMessage());
        return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(UnsupportedProxyTypeException.class)
    public ResponseEntity<Map<String, String>> handleProxyType(UnsupportedProxyTypeException e) {
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE).body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(ProxyUpstreamException.class)
    public ResponseEntity<Map<String, String>> handleProxyUpstream(ProxyUpstreamException e) {
        log.warn("Proxy upstream failed: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(OrderValidationException.class)
    public ResponseEntity<Map<String, String>> handleOrderValidation(OrderValidationException e) {
        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(PartnerNotFoundException.class)
    public ResponseEntity<Map<String, String>> handlePartnerNotFound(PartnerNotFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(PartnerValidationException.class)
    public ResponseEntity<Map<String, String>> handlePartnerValidation(PartnerValidationException e) {
        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(PartnerInfoValidationException.class)
    public ResponseEntity<Map<String, String>> handlePartnerInfoValidation(PartnerInfoValidationException e) {
        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, String>> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        return ResponseEntity.badRequest().body(Map.of("error", "Invalid request parameter"));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> handleUnreadable(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest().body(Map.of("error", "Malformed request body"));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Map<String, String>> handleNoResource(NoResourceFoundException e) {
        return ResponseEntity.notFound().build();
    }
}
