package org.romaric.teacherservice.exceptions;

/**
 * Levée quand un enseignant avec le même prénom et nom existe déjà → HTTP 409.
 */
public class TeacherAlreadyExistsException extends RuntimeException {
    public TeacherAlreadyExistsException(String message) {
        super(message);
    }
}
