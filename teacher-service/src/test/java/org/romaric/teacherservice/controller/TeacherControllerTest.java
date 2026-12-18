package org.romaric.teacherservice.controller;

import org.junit.jupiter.api.Test;
import org.romaric.teacherservice.client.DepartementClient;
import org.romaric.teacherservice.config.AuthorProperties;
import org.romaric.teacherservice.dto.TeacherRequestDTO;
import org.romaric.teacherservice.dto.TeacherResponseDTO;
import org.romaric.teacherservice.exceptions.DepartementServiceUnavailableException;
import org.romaric.teacherservice.exceptions.TeacherNotFoundException;
import org.romaric.teacherservice.repository.TeacherRepository;
import org.romaric.teacherservice.service.TeacherService;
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
@WebMvcTest(controllers = TeacherController.class,
        properties = "spring.cloud.config.enabled=false")   // pas d'appel au Config Server
class TeacherControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TeacherService teacherService;

    @MockitoBean
    private AuthorProperties authorProperties;

    // Utilisé par le CommandLineRunner (données de test) de TeacherServiceApplication
    @MockitoBean
    private TeacherRepository teacherRepository;

    // Le client Feign est déclaré par @EnableFeignClients : on le simule aussi
    @MockitoBean
    private DepartementClient departementClient;

    @Test
    void post_valide_sansDepartement_renvoie201() throws Exception {
        when(teacherService.createTeacher(any(TeacherRequestDTO.class)))
                .thenReturn(new TeacherResponseDTO(4L, "Ada", "Lovelace", null, null));

        mockMvc.perform(post("/api/teachers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Ada\",\"lastName\":\"Lovelace\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(4))
                .andExpect(jsonPath("$.lastName").value("Lovelace"));
    }

    @Test
    void post_invalide_renvoie400AvecErreursParChamp() throws Exception {
        mockMvc.perform(post("/api/teachers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"\",\"depCode\":\"info\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.firstName").value("Le prénom est obligatoire"))
                .andExpect(jsonPath("$.errors.lastName").value("Le nom est obligatoire"))
                .andExpect(jsonPath("$.errors.depCode").exists());

        verify(teacherService, never()).createTeacher(any());
    }

    @Test
    void getById_inexistant_renvoie404() throws Exception {
        when(teacherService.getTeacherById(99L))
                .thenThrow(new TeacherNotFoundException("Enseignant introuvable avec l'id 99"));

        mockMvc.perform(get("/api/teachers/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Enseignant introuvable avec l'id 99"));
    }

    @Test
    void getWithDepartement_serviceIndisponible_renvoie503() throws Exception {
        when(teacherService.getTeacherWithDepartement(1L))
                .thenThrow(new DepartementServiceUnavailableException(
                        "Le departement-service est indisponible (circuit ouvert), réessayez plus tard", null));

        mockMvc.perform(get("/api/teachers/1/departement"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503));
    }
}
