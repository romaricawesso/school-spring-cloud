package org.romaric.departementservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Données envoyées par le client pour créer ou modifier un département.
 * Les règles ci-dessous sont vérifiées grâce à @Valid dans le controller :
 * si l'une échoue, la requête est refusée avec un HTTP 400 (voir GlobalExceptionHandler).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DepartementRequestDTO {

    @NotBlank(message = "Le nom du département est obligatoire")
    @Size(min = 2, max = 100, message = "Le nom du département doit contenir entre 2 et 100 caractères")
    private String depName;

    @NotBlank(message = "Le code du département est obligatoire")
    @Pattern(regexp = "^[A-Z0-9]{2,10}$",
            message = "Le code du département doit contenir de 2 à 10 lettres majuscules ou chiffres (ex. INFO)")
    private String depCode;
}
