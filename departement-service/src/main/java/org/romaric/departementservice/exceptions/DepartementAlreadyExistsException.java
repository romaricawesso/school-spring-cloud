package org.romaric.departementservice.exceptions;

/**
 * Levée quand on veut créer/modifier un département avec un code déjà utilisé → HTTP 409.
 */
public class DepartementAlreadyExistsException extends RuntimeException {
    public DepartementAlreadyExistsException(String message) {
        super(message);
    }
}
