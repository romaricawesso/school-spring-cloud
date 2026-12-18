package org.romaric.departementservice.controller;

import org.romaric.departementservice.config.AuthorProperties;
import org.romaric.departementservice.dto.DepartementRequestDTO;
import org.romaric.departementservice.dto.DepartementResponseDTO;
import org.romaric.departementservice.service.DepartementService;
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
@RequestMapping("/api/departements")
public class DepartementController {

    private final DepartementService departementService;

    @Value("${build.version}")
    private String buildVersion;

    // Propriétés author.name / author.email de application.yaml
    private final AuthorProperties authorProperties;

    public DepartementController(DepartementService departementService,
                                 AuthorProperties authorProperties) {
        this.departementService = departementService;
        this.authorProperties = authorProperties;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DepartementResponseDTO create(@Valid @RequestBody DepartementRequestDTO request) {
        return departementService.createDepartement(request);
    }

    @GetMapping
    public List<DepartementResponseDTO> getAll() {
        return departementService.getAllDepartements();
    }

    @GetMapping("/{id}")
    public DepartementResponseDTO getById(@PathVariable Long id) {
        return departementService.getDepartementById(id);
    }

    @GetMapping("/code/{depCode}")
    public DepartementResponseDTO getByCode(@PathVariable String depCode) {
        return departementService.getDepartementByCode(depCode);
    }

    @PutMapping("/{id}")
    public DepartementResponseDTO update(@PathVariable Long id,
                                         @Valid @RequestBody DepartementRequestDTO request) {
        return departementService.updateDepartement(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        departementService.deleteDepartement(id);
    }

    @GetMapping("/version")
    public ResponseEntity<String> version(){
        return ResponseEntity.status(HttpStatus.OK).body(buildVersion);
    }

    @GetMapping("/author")
    public ResponseEntity<AuthorProperties> author() {
        return ResponseEntity.ok(authorProperties);
    }
}
