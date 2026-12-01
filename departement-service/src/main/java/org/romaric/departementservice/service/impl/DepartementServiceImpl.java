package org.romaric.departementservice.service.impl;

import lombok.RequiredArgsConstructor;
import org.romaric.departementservice.dto.DepartementRequestDTO;
import org.romaric.departementservice.dto.DepartementResponseDTO;
import org.romaric.departementservice.entities.Departement;
import org.romaric.departementservice.exceptions.DepartementAlreadyExistsException;
import org.romaric.departementservice.exceptions.DepartementNotFoundException;
import org.romaric.departementservice.repository.DepartementRepository;
import org.romaric.departementservice.service.DepartementService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
@RequiredArgsConstructor
public class DepartementServiceImpl implements DepartementService {

    private final DepartementRepository departementRepository;

    @Override
    public DepartementResponseDTO createDepartement(DepartementRequestDTO request) {
        if (departementRepository.findByDepCode(request.getDepCode()) != null) {
            throw new DepartementAlreadyExistsException(
                    "Un département avec le code " + request.getDepCode() + " existe déjà");
        }
        Departement departement = Departement.builder()
                .depName(request.getDepName())
                .depCode(request.getDepCode())
                .build();
        return toResponse(departementRepository.save(departement));
    }

    @Override
    @Transactional(readOnly = true)
    public DepartementResponseDTO getDepartementById(Long id) {
        return toResponse(findOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public DepartementResponseDTO getDepartementByCode(String depCode) {
        Departement departement = departementRepository.findByDepCode(depCode);
        if (departement == null) {
            throw new DepartementNotFoundException("Département introuvable avec le code " + depCode);
        }
        return toResponse(departement);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DepartementResponseDTO> getAllDepartements() {
        return departementRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public DepartementResponseDTO updateDepartement(Long id, DepartementRequestDTO request) {
        Departement departement = findOrThrow(id);
        if (!departement.getDepCode().equals(request.getDepCode())
                && departementRepository.findByDepCode(request.getDepCode()) != null) {
            throw new DepartementAlreadyExistsException(
                    "Un département avec le code " + request.getDepCode() + " existe déjà");
        }
        departement.setDepName(request.getDepName());
        departement.setDepCode(request.getDepCode());
        return toResponse(departementRepository.save(departement));
    }

    @Override
    public void deleteDepartement(Long id) {
        departementRepository.delete(findOrThrow(id));
    }

    private Departement findOrThrow(Long id) {
        return departementRepository.findById(id)
                .orElseThrow(() -> new DepartementNotFoundException("Département introuvable avec l'id " + id));
    }

    private DepartementResponseDTO toResponse(Departement departement) {
        return DepartementResponseDTO.builder()
                .id(departement.getId())
                .depName(departement.getDepName())
                .depCode(departement.getDepCode())
                .build();
    }
}
