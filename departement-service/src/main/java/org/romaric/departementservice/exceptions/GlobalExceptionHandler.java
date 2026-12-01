package org.romaric.departementservice.exceptions;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;

/**
 * Intercepte les exceptions levées par TOUS les controllers
 * et les transforme en réponse HTTP propre (code + JSON).
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(DepartementNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(DepartementNotFoundException ex,
                                                        HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage(), request);
    }

    @ExceptionHandler(DepartementAlreadyExistsException.class)
    public ResponseEntity<ErrorResponse> handleAlreadyExists(DepartementAlreadyExistsException ex,
                                                             HttpServletRequest request) {
        return build(HttpStatus.CONFLICT, ex.getMessage(), request);
    }

    // Filet de sécurité : toute autre erreur
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleOther(Exception ex, HttpServletRequest request) {
        // Erreurs "normales" de Spring MVC (URL inexistante → 404, mauvaise méthode → 405, ...) :
        // elles connaissent déjà leur code HTTP, on le garde au lieu de renvoyer 500
        if (ex instanceof org.springframework.web.ErrorResponse springError) {
            HttpStatus status = HttpStatus.valueOf(springError.getStatusCode().value());
            return build(status, springError.getBody().getDetail(), request);
        }
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Erreur interne du serveur", request);
    }

    private ResponseEntity<ErrorResponse> build(HttpStatus status, String message,
                                                HttpServletRequest request) {
        ErrorResponse body = ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(status.value())
                .error(status.getReasonPhrase())
                .message(message)
                .path(request.getRequestURI())
                .build();
        return ResponseEntity.status(status).body(body);
    }
}
