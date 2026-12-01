package org.romaric.teacherservice.exceptions;

/**
 * Levée quand le departement-service ne répond pas (arrêté, injoignable) → HTTP 503.
 */
public class DepartementServiceUnavailableException extends RuntimeException {
    public DepartementServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
