package org.romaric.departementservice.exceptions;

/**
 * Levée quand on cherche un département qui n'existe pas → HTTP 404.
 */
public class DepartementNotFoundException extends RuntimeException {
    public DepartementNotFoundException(String message) {
        super(message);
    }
}
