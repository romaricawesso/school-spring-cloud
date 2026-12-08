package org.romaric.teacherservice.service.impl;

import lombok.RequiredArgsConstructor;
import org.romaric.teacherservice.client.DepartementServiceCaller;
import org.romaric.teacherservice.dto.APIResponseDTO;
import org.romaric.teacherservice.dto.DepartementResponseDTO;
import org.romaric.teacherservice.dto.TeacherRequestDTO;
import org.romaric.teacherservice.dto.TeacherResponseDTO;
import org.romaric.teacherservice.entities.Teacher;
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
    // Appels vers departement-service via OpenFeign, protégés par le circuit breaker
    private final DepartementServiceCaller departementServiceCaller;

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

        // GET /api/departements/code/{depCode} via OpenFeign + circuit breaker :
        // département inexistant → 404 ; service en panne ou circuit ouvert → 503
        DepartementResponseDTO departement =
                departementServiceCaller.getDepartementByCode(teacher.getDepCode());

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
     * Récupère le nom du département (Feign + circuit breaker).
     * Réponse de repli si le département n'existe pas, si le departement-service
     * est arrêté ou si le circuit est ouvert : null, au lieu de faire échouer
     * toute la requête.
     */
    private String fetchDepName(String depCode) {
        return departementServiceCaller.getDepartementNameOrNull(depCode);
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
