package org.romaric.departementservice.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Entity
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Departement {
    @Id
    @GeneratedValue
    private Long id;
    private String depName;
    // Unique en base : 2 instances partagent la même base MySQL, la base
    // garantit qu'aucun code n'existe en double
    @Column(unique = true)
    private String depCode;
}
