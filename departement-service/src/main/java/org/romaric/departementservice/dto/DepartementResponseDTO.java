package org.romaric.departementservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Données renvoyées au client pour un département.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DepartementResponseDTO {
    private Long id;
    private String depName;
    private String depCode;
}
