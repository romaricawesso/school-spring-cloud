package org.romaric.teacherservice.service;

import org.romaric.teacherservice.dto.APIResponseDTO;
import org.romaric.teacherservice.dto.TeacherRequestDTO;
import org.romaric.teacherservice.dto.TeacherResponseDTO;

import java.util.List;

public interface TeacherService {

    TeacherResponseDTO createTeacher(TeacherRequestDTO request);

    TeacherResponseDTO getTeacherById(Long id);

    // Enseignant + son département (récupéré auprès du departement-service via OpenFeign)
    APIResponseDTO getTeacherWithDepartement(Long id);

    List<TeacherResponseDTO> getTeachersByLastName(String lastName);

    List<TeacherResponseDTO> getAllTeachers();

    TeacherResponseDTO updateTeacher(Long id, TeacherRequestDTO request);

    void deleteTeacher(Long id);
}
