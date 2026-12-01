package org.romaric.teacherservice.exceptions;

/**
 * Levée quand on cherche un enseignant qui n'existe pas → HTTP 404.
 */
public class TeacherNotFoundException extends RuntimeException {
    public TeacherNotFoundException(String message) {
        super(message);
    }
}
