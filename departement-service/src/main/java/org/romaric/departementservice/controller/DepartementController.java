package org.romaric.departementservice.controller;

import lombok.RequiredArgsConstructor;
import org.romaric.departementservice.dto.DepartementRequestDTO;
import org.romaric.departementservice.dto.DepartementResponseDTO;
import org.romaric.departementservice.service.DepartementService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/departements")
@RequiredArgsConstructor
public class DepartementController {

    private final DepartementService departementService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DepartementResponseDTO create(@RequestBody DepartementRequestDTO request) {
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
                                         @RequestBody DepartementRequestDTO request) {
        return departementService.updateDepartement(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        departementService.deleteDepartement(id);
    }
}
