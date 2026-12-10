package org.romaric.teacherservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Données envoyées par le client pour créer ou modifier un enseignant.
 * Les règles ci-dessous sont vérifiées grâce à @Valid dans le controller :
 * si l'une échoue, la requête est refusée avec un HTTP 400 (voir GlobalExceptionHandler).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TeacherRequestDTO {

    @NotBlank(message = "Le prénom est obligatoire")
    @Size(max = 50, message = "Le prénom ne doit pas dépasser 50 caractères")
    private String firstName;

    @NotBlank(message = "Le nom est obligatoire")
    @Size(max = 50, message = "Le nom ne doit pas dépasser 50 caractères")
    private String lastName;

    // Facultatif (un enseignant peut ne pas avoir de département),
    // mais s'il est donné il doit avoir le même format que dans departement-service
    @Pattern(regexp = "^[A-Z0-9]{2,10}$",
            message = "Le code du département doit contenir de 2 à 10 lettres majuscules ou chiffres (ex. INFO)")
    private String depCode;
}
