package org.romaric.departementservice.exceptions;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Corps JSON renvoyé au client quand une erreur se produit.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ErrorResponse {
    private LocalDateTime timestamp;
    private int status;
    private String error;
    private String message;
    private String path;

    // Erreurs de validation, champ par champ (ex. "depCode" -> "Le code ... est obligatoire").
    // Absent du JSON pour les autres erreurs.
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Map<String, String> errors;
}
