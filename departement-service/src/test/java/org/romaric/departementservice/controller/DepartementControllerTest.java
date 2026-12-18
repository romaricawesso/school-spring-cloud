package org.romaric.departementservice.controller;

import org.junit.jupiter.api.Test;
import org.romaric.departementservice.config.AuthorProperties;
import org.romaric.departementservice.dto.DepartementRequestDTO;
import org.romaric.departementservice.dto.DepartementResponseDTO;
import org.romaric.departementservice.exceptions.DepartementAlreadyExistsException;
import org.romaric.departementservice.exceptions.DepartementNotFoundException;
import org.romaric.departementservice.repository.DepartementRepository;
import org.romaric.departementservice.service.DepartementService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.cloud.autoconfigure.RefreshAutoConfiguration;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests de la couche web seule (@WebMvcTest) : controller + validation des DTO
 * + GlobalExceptionHandler. Le service est simulé, pas de base ni d'Eureka.
 */
// Le controller est en @RefreshScope : la tranche @WebMvcTest ne charge pas ce scope,
// on l'ajoute explicitement
@ImportAutoConfiguration(RefreshAutoConfiguration.class)
@WebMvcTest(controllers = DepartementController.class,
        properties = "spring.cloud.config.enabled=false")   // pas d'appel au Config Server
class DepartementControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DepartementService departementService;

    @MockitoBean
    private AuthorProperties authorProperties;

    // Utilisé par le CommandLineRunner (données de test) de DepartementServiceApplication
    @MockitoBean
    private DepartementRepository departementRepository;

    @Test
    void post_valide_renvoie201() throws Exception {
        when(departementService.createDepartement(any(DepartementRequestDTO.class)))
                .thenReturn(new DepartementResponseDTO(4L, "Chimie", "CHIM"));

        mockMvc.perform(post("/api/departements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"depName\":\"Chimie\",\"depCode\":\"CHIM\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(4))
                .andExpect(jsonPath("$.depCode").value("CHIM"));
    }

    @Test
    void post_champsManquants_renvoie400AvecErreursParChamp() throws Exception {
        mockMvc.perform(post("/api/departements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.depName").value("Le nom du département est obligatoire"))
                .andExpect(jsonPath("$.errors.depCode").value("Le code du département est obligatoire"));

        verify(departementService, never()).createDepartement(any());
    }

    @Test
    void post_codeMalForme_renvoie400() throws Exception {
        mockMvc.perform(post("/api/departements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"depName\":\"Chimie\",\"depCode\":\"chimie!\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.depCode").exists())
                .andExpect(jsonPath("$.errors.depName").doesNotExist());
    }

    @Test
    void post_jsonMalForme_renvoie400() throws Exception {
        mockMvc.perform(post("/api/departements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{depName"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Corps de la requête absent ou JSON invalide"));
    }

    @Test
    void post_codeDejaUtilise_renvoie409() throws Exception {
        when(departementService.createDepartement(any(DepartementRequestDTO.class)))
                .thenThrow(new DepartementAlreadyExistsException("Un département avec le code INFO existe déjà"));

        mockMvc.perform(post("/api/departements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"depName\":\"Informatique\",\"depCode\":\"INFO\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void getByCode_inexistant_renvoie404() throws Exception {
        when(departementService.getDepartementByCode("XYZ"))
                .thenThrow(new DepartementNotFoundException("Département introuvable avec le code XYZ"));

        mockMvc.perform(get("/api/departements/code/XYZ"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Département introuvable avec le code XYZ"))
                .andExpect(jsonPath("$.path").value("/api/departements/code/XYZ"))
                .andExpect(jsonPath("$.errors").doesNotExist());
    }
}
