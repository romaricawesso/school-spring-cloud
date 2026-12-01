package org.romaric.teacherservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Données envoyées par le client pour créer ou modifier un enseignant.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TeacherRequestDTO {
    private String firstName;
    private String lastName;
    private String depCode;
}
