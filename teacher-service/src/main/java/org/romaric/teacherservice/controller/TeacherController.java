package org.romaric.teacherservice.controller;

import lombok.RequiredArgsConstructor;
import org.romaric.teacherservice.dto.APIResponseDTO;
import org.romaric.teacherservice.dto.TeacherRequestDTO;
import org.romaric.teacherservice.dto.TeacherResponseDTO;
import org.romaric.teacherservice.service.TeacherService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/teachers")
@RequiredArgsConstructor
public class TeacherController {

    private final TeacherService teacherService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TeacherResponseDTO create(@RequestBody TeacherRequestDTO request) {
        return teacherService.createTeacher(request);
    }

    @GetMapping
    public List<TeacherResponseDTO> getAll() {
        return teacherService.getAllTeachers();
    }

    @GetMapping("/{id}")
    public TeacherResponseDTO getById(@PathVariable Long id) {
        return teacherService.getTeacherById(id);
    }

    // Enseignant + son département (appel au departement-service)
    @GetMapping("/{id}/departement")
    public APIResponseDTO getWithDepartement(@PathVariable Long id) {
        return teacherService.getTeacherWithDepartement(id);
    }

    @GetMapping("/lastname/{lastName}")
    public List<TeacherResponseDTO> getByLastName(@PathVariable String lastName) {
        return teacherService.getTeachersByLastName(lastName);
    }

    @PutMapping("/{id}")
    public TeacherResponseDTO update(@PathVariable Long id, @RequestBody TeacherRequestDTO request) {
        return teacherService.updateTeacher(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        teacherService.deleteTeacher(id);
    }
}
