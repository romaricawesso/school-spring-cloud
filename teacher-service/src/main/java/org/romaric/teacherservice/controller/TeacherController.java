package org.romaric.teacherservice.controller;

import lombok.RequiredArgsConstructor;
import org.romaric.teacherservice.config.AuthorProperties;
import org.romaric.teacherservice.dto.APIResponseDTO;
import org.romaric.teacherservice.dto.TeacherRequestDTO;
import org.romaric.teacherservice.dto.TeacherResponseDTO;
import org.romaric.teacherservice.service.TeacherService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// @RefreshScope : après un refresh (Spring Cloud Bus), le controller est recréé et
// les champs @Value (build.version) sont relus. AuthorProperties (@ConfigurationProperties)
// se met à jour tout seul, sans cette annotation.
@RefreshScope
@RestController
@RequestMapping("/api/teachers")
@RequiredArgsConstructor
public class TeacherController {

    private final TeacherService teacherService;

    // Propriétés author.name / author.email (Config Server, sinon application.yaml)
    private final AuthorProperties authorProperties;

    @Value("${build.version}")
    private String buildVersion;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TeacherResponseDTO create(@Valid @RequestBody TeacherRequestDTO request) {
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
    public TeacherResponseDTO update(@PathVariable Long id, @Valid @RequestBody TeacherRequestDTO request) {
        return teacherService.updateTeacher(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        teacherService.deleteTeacher(id);
    }

    @GetMapping("/version")
    public ResponseEntity<String> version() {
        return ResponseEntity.ok(buildVersion);
    }

    @GetMapping("/author")
    public ResponseEntity<AuthorProperties> author() {
        return ResponseEntity.ok(authorProperties);
    }
}
