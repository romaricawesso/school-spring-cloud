package org.romaric.teacherservice.dto;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Réponse combinée : l'enseignant (teacher-service) + son département (departement-service).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class APIResponseDTO {
    private TeacherResponseDTO teacher;
    private DepartementResponseDTO departement;
}
