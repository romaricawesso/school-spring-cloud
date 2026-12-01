package org.romaric.departementservice.service;

import org.romaric.departementservice.dto.DepartementRequestDTO;
import org.romaric.departementservice.dto.DepartementResponseDTO;

import java.util.List;

public interface DepartementService {

    DepartementResponseDTO createDepartement(DepartementRequestDTO request);

    DepartementResponseDTO getDepartementById(Long id);

    DepartementResponseDTO getDepartementByCode(String depCode);

    List<DepartementResponseDTO> getAllDepartements();

    DepartementResponseDTO updateDepartement(Long id, DepartementRequestDTO request);

    void deleteDepartement(Long id);
}
