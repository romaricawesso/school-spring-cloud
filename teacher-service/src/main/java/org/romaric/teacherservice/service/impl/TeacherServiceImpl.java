package org.romaric.teacherservice.service.impl;

import feign.FeignException;
import feign.RetryableException;
import lombok.RequiredArgsConstructor;
import org.romaric.teacherservice.client.DepartementClient;
import org.romaric.teacherservice.dto.APIResponseDTO;
import org.romaric.teacherservice.dto.DepartementResponseDTO;
import org.romaric.teacherservice.dto.TeacherRequestDTO;
import org.romaric.teacherservice.dto.TeacherResponseDTO;
import org.romaric.teacherservice.entities.Teacher;
import org.romaric.teacherservice.exceptions.DepartementNotFoundException;
import org.romaric.teacherservice.exceptions.DepartementServiceUnavailableException;
import org.romaric.teacherservice.exceptions.TeacherAlreadyExistsException;
import org.romaric.teacherservice.exceptions.TeacherNotFoundException;
import org.romaric.teacherservice.repository.TeacherRepository;
import org.romaric.teacherservice.service.TeacherService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
@RequiredArgsConstructor
public class TeacherServiceImpl implements TeacherService {

    private final TeacherRepository teacherRepository;
    private final DepartementClient departementClient;

    @Override
    public TeacherResponseDTO createTeacher(TeacherRequestDTO request) {
        if (teacherRepository.existsByFirstNameIgnoreCaseAndLastNameIgnoreCase(
                request.getFirstName(), request.getLastName())) {
            throw new TeacherAlreadyExistsException("L'enseignant "
                    + request.getFirstName() + " " + request.getLastName() + " existe déjà");
        }
        Teacher teacher = Teacher.builder()
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .depCode(request.getDepCode())
                .build();
        return toResponse(teacherRepository.save(teacher));
    }

    @Override
    @Transactional(readOnly = true)
    public TeacherResponseDTO getTeacherById(Long id) {
        return toResponse(findOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public APIResponseDTO getTeacherWithDepartement(Long id) {
        Teacher teacher = findOrThrow(id);

        // Appel HTTP vers le departement-service : GET /api/departements/code/{depCode}
        // Appel via OpenFeign : on appelle une simple méthode Java
        DepartementResponseDTO departement;
        try {
            departement = departementClient.getDepartementByCode(teacher.getDepCode());
        } catch (FeignException.NotFound ex) {
            // Le departement-service a répondu 404 (→ 404)
            throw new DepartementNotFoundException(
                    "Département introuvable avec le code " + teacher.getDepCode());
        } catch (RetryableException | FeignException.ServiceUnavailable ex) {
            // Service injoignable, ou aucune instance enregistrée dans Eureka (→ 503)
            throw new DepartementServiceUnavailableException(
                    "Le departement-service est indisponible, réessayez plus tard", ex);
        }

        // On a déjà le département : pas besoin d'un 2e appel pour le depName
        return new APIResponseDTO(toResponse(teacher, departement.getDepName()), departement);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TeacherResponseDTO> getTeachersByLastName(String lastName) {
        return toResponses(teacherRepository.findByLastNameIgnoreCase(lastName));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TeacherResponseDTO> getAllTeachers() {
        return toResponses(teacherRepository.findAll());
    }

    @Override
    public TeacherResponseDTO updateTeacher(Long id, TeacherRequestDTO request) {
        Teacher teacher = findOrThrow(id);
        boolean nameChanged = !teacher.getFirstName().equalsIgnoreCase(request.getFirstName())
                || !teacher.getLastName().equalsIgnoreCase(request.getLastName());
        if (nameChanged && teacherRepository.existsByFirstNameIgnoreCaseAndLastNameIgnoreCase(
                request.getFirstName(), request.getLastName())) {
            throw new TeacherAlreadyExistsException("L'enseignant "
                    + request.getFirstName() + " " + request.getLastName() + " existe déjà");
        }
        teacher.setFirstName(request.getFirstName());
        teacher.setLastName(request.getLastName());
        teacher.setDepCode(request.getDepCode());
        return toResponse(teacherRepository.save(teacher));
    }

    @Override
    public void deleteTeacher(Long id) {
        teacherRepository.delete(findOrThrow(id));
    }

    private Teacher findOrThrow(Long id) {
        return teacherRepository.findById(id)
                .orElseThrow(() -> new TeacherNotFoundException("Enseignant introuvable avec l'id " + id));
    }

    /**
     * Récupère le nom du département via Feign.
     * Si le département n'existe pas ou si le departement-service est arrêté,
     * on renvoie null au lieu de faire échouer toute la requête.
     */
    private String fetchDepName(String depCode) {
        if (depCode == null) {
            return null;
        }
        try {
            return departementClient.getDepartementByCode(depCode).getDepName();
        } catch (FeignException ex) { // 404, service injoignable, etc.
            return null;
        }
    }

    // Pour une liste : un seul appel par depCode différent (pas un appel par enseignant)
    private List<TeacherResponseDTO> toResponses(List<Teacher> teachers) {
        Map<String, String> depNames = new HashMap<>();
        return teachers.stream()
                .map(t -> toResponse(t, t.getDepCode() == null ? null
                        : depNames.computeIfAbsent(t.getDepCode(), this::fetchDepName)))
                .toList();
    }

    private TeacherResponseDTO toResponse(Teacher teacher) {
        return toResponse(teacher, fetchDepName(teacher.getDepCode()));
    }

    private TeacherResponseDTO toResponse(Teacher teacher, String depName) {
        return TeacherResponseDTO.builder()
                .id(teacher.getId())
                .firstName(teacher.getFirstName())
                .lastName(teacher.getLastName())
                .depCode(teacher.getDepCode())
                .depName(depName)
                .build();
    }
}
