package org.romaric.teacherservice.exceptions;

/**
 * Levée quand le departement-service répond 404 (département inexistant) → HTTP 404.
 */
public class DepartementNotFoundException extends RuntimeException {
    public DepartementNotFoundException(String message) {
        super(message);
    }
}
