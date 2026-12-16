package org.romaric.teacherservice.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.romaric.teacherservice.client.DepartementServiceCaller;
import org.romaric.teacherservice.dto.APIResponseDTO;
import org.romaric.teacherservice.dto.DepartementResponseDTO;
import org.romaric.teacherservice.dto.TeacherRequestDTO;
import org.romaric.teacherservice.dto.TeacherResponseDTO;
import org.romaric.teacherservice.entities.Teacher;
import org.romaric.teacherservice.exceptions.DepartementServiceUnavailableException;
import org.romaric.teacherservice.exceptions.TeacherAlreadyExistsException;
import org.romaric.teacherservice.exceptions.TeacherNotFoundException;
import org.romaric.teacherservice.repository.TeacherRepository;
import org.romaric.teacherservice.service.impl.TeacherServiceImpl;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Tests unitaires de la logique métier : le repository et les appels vers
 * departement-service (DepartementServiceCaller) sont simulés avec Mockito.
 */
@ExtendWith(MockitoExtension.class)
class TeacherServiceImplTest {

    @Mock
    private TeacherRepository teacherRepository;

    @Mock
    private DepartementServiceCaller departementServiceCaller;

    @InjectMocks
    private TeacherServiceImpl teacherService;

    private static Teacher teacher(Long id, String first, String last, String depCode) {
        return Teacher.builder().id(id).firstName(first).lastName(last).depCode(depCode).build();
    }

    @Test
    void createTeacher_enregistreEtAjouteLeNomDuDepartement() {
        when(teacherRepository.existsByFirstNameIgnoreCaseAndLastNameIgnoreCase("Ada", "Lovelace"))
                .thenReturn(false);
        when(teacherRepository.save(any(Teacher.class)))
                .thenAnswer(inv -> { Teacher t = inv.getArgument(0); t.setId(7L); return t; });
        when(departementServiceCaller.getDepartementNameOrNull("INFO")).thenReturn("Informatique");

        TeacherResponseDTO result = teacherService.createTeacher(
                new TeacherRequestDTO("Ada", "Lovelace", "INFO"));

        assertThat(result.getId()).isEqualTo(7L);
        assertThat(result.getDepName()).isEqualTo("Informatique");
    }

    @Test
    void createTeacher_dejaExistant_leveUneExceptionSansEnregistrer() {
        when(teacherRepository.existsByFirstNameIgnoreCaseAndLastNameIgnoreCase("Jean", "Dupont"))
                .thenReturn(true);

        assertThatThrownBy(() -> teacherService.createTeacher(
                new TeacherRequestDTO("Jean", "Dupont", "INFO")))
                .isInstanceOf(TeacherAlreadyExistsException.class);

        verify(teacherRepository, never()).save(any());
    }

    @Test
    void getTeacherById_departementServiceEnPanne_renvoieQuandMemeLEnseignant() {
        when(teacherRepository.findById(1L)).thenReturn(Optional.of(teacher(1L, "Jean", "Dupont", "INFO")));
        // réponse de repli du circuit breaker : null
        when(departementServiceCaller.getDepartementNameOrNull("INFO")).thenReturn(null);

        TeacherResponseDTO result = teacherService.getTeacherById(1L);

        assertThat(result.getLastName()).isEqualTo("Dupont");
        assertThat(result.getDepName()).isNull();
    }

    @Test
    void getTeacherById_inexistant_leveNotFound() {
        when(teacherRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> teacherService.getTeacherById(99L))
                .isInstanceOf(TeacherNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void getTeacherWithDepartement_unSeulAppelVersDepartementService() {
        when(teacherRepository.findById(1L)).thenReturn(Optional.of(teacher(1L, "Jean", "Dupont", "INFO")));
        when(departementServiceCaller.getDepartementByCode("INFO"))
                .thenReturn(new DepartementResponseDTO(1L, "Informatique", "INFO"));

        APIResponseDTO result = teacherService.getTeacherWithDepartement(1L);

        assertThat(result.getTeacher().getDepName()).isEqualTo("Informatique");
        assertThat(result.getDepartement().getDepCode()).isEqualTo("INFO");
        verify(departementServiceCaller, times(1)).getDepartementByCode("INFO");
        verify(departementServiceCaller, never()).getDepartementNameOrNull(any());
    }

    @Test
    void getTeacherWithDepartement_serviceIndisponible_propageLException() {
        when(teacherRepository.findById(1L)).thenReturn(Optional.of(teacher(1L, "Jean", "Dupont", "INFO")));
        when(departementServiceCaller.getDepartementByCode("INFO"))
                .thenThrow(new DepartementServiceUnavailableException("indisponible", null));

        assertThatThrownBy(() -> teacherService.getTeacherWithDepartement(1L))
                .isInstanceOf(DepartementServiceUnavailableException.class);
    }

    @Test
    void getAllTeachers_unSeulAppelParCodeDeDepartement() {
        when(teacherRepository.findAll()).thenReturn(List.of(
                teacher(1L, "Jean", "Dupont", "INFO"),
                teacher(2L, "Alan", "Turing", "INFO"),
                teacher(3L, "Marie", "Curie", "PHY"),
                teacher(4L, "Sans", "Departement", null)));
        when(departementServiceCaller.getDepartementNameOrNull("INFO")).thenReturn("Informatique");
        when(departementServiceCaller.getDepartementNameOrNull("PHY")).thenReturn("Physique");

        List<TeacherResponseDTO> result = teacherService.getAllTeachers();

        assertThat(result).extracting(TeacherResponseDTO::getDepName)
                .containsExactly("Informatique", "Informatique", "Physique", null);
        verify(departementServiceCaller, times(1)).getDepartementNameOrNull("INFO");
        verify(departementServiceCaller, times(1)).getDepartementNameOrNull("PHY");
        verifyNoMoreInteractions(departementServiceCaller);
    }

    @Test
    void updateTeacher_nouveauNomDejaPris_leveUneException() {
        when(teacherRepository.findById(1L)).thenReturn(Optional.of(teacher(1L, "Jean", "Dupont", "INFO")));
        when(teacherRepository.existsByFirstNameIgnoreCaseAndLastNameIgnoreCase("Marie", "Curie"))
                .thenReturn(true);

        assertThatThrownBy(() -> teacherService.updateTeacher(1L,
                new TeacherRequestDTO("Marie", "Curie", "PHY")))
                .isInstanceOf(TeacherAlreadyExistsException.class);

        verify(teacherRepository, never()).save(any());
    }

    @Test
    void updateTeacher_memeNom_changeSeulementLeDepartement() {
        Teacher existant = teacher(1L, "Jean", "Dupont", "INFO");
        when(teacherRepository.findById(1L)).thenReturn(Optional.of(existant));
        when(teacherRepository.save(existant)).thenReturn(existant);
        when(departementServiceCaller.getDepartementNameOrNull("MATH")).thenReturn("Mathematiques");

        // même nom, casse différente : ce n'est pas un doublon
        TeacherResponseDTO result = teacherService.updateTeacher(1L,
                new TeacherRequestDTO("jean", "DUPONT", "MATH"));

        assertThat(result.getDepCode()).isEqualTo("MATH");
        assertThat(result.getDepName()).isEqualTo("Mathematiques");
        verify(teacherRepository, never()).existsByFirstNameIgnoreCaseAndLastNameIgnoreCase(any(), any());
    }

    @Test
    void deleteTeacher_supprimeLEntiteTrouvee() {
        Teacher existant = teacher(1L, "Jean", "Dupont", "INFO");
        when(teacherRepository.findById(1L)).thenReturn(Optional.of(existant));

        teacherService.deleteTeacher(1L);

        verify(teacherRepository).delete(existant);
    }
}
