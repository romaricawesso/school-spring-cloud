package org.romaric.departementservice.repository;

import org.romaric.departementservice.entities.Departement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DepartementRepository extends JpaRepository<Departement, Long> {

    Departement findByDepCode(String code);
}
