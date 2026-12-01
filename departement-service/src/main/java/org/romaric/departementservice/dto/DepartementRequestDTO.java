package org.romaric.departementservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Données envoyées par le client pour créer ou modifier un département.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DepartementRequestDTO {
    private String depName;
    private String depCode;
}
