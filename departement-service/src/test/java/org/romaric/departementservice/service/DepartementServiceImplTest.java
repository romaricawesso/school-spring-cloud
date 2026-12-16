package org.romaric.departementservice.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.romaric.departementservice.dto.DepartementRequestDTO;
import org.romaric.departementservice.dto.DepartementResponseDTO;
import org.romaric.departementservice.entities.Departement;
import org.romaric.departementservice.exceptions.DepartementAlreadyExistsException;
import org.romaric.departementservice.exceptions.DepartementNotFoundException;
import org.romaric.departementservice.repository.DepartementRepository;
import org.romaric.departementservice.service.impl.DepartementServiceImpl;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Tests unitaires de la logique métier : le repository est simulé (Mockito),
 * aucune base de données ni Spring n'est démarré.
 */
@ExtendWith(MockitoExtension.class)
class DepartementServiceImplTest {

    @Mock
    private DepartementRepository departementRepository;

    @InjectMocks
    private DepartementServiceImpl departementService;

    private static Departement departement(Long id, String name, String code) {
        return Departement.builder().id(id).depName(name).depCode(code).build();
    }

    @Test
    void createDepartement_enregistreEtRenvoieLeDepartement() {
        when(departementRepository.findByDepCode("CHIM")).thenReturn(null);
        when(departementRepository.save(any(Departement.class)))
                .thenAnswer(inv -> { Departement d = inv.getArgument(0); d.setId(10L); return d; });

        DepartementResponseDTO result = departementService.createDepartement(
                new DepartementRequestDTO("Chimie", "CHIM"));

        assertThat(result.getId()).isEqualTo(10L);
        assertThat(result.getDepName()).isEqualTo("Chimie");
        assertThat(result.getDepCode()).isEqualTo("CHIM");
    }

    @Test
    void createDepartement_codeDejaUtilise_leveUneExceptionSansEnregistrer() {
        when(departementRepository.findByDepCode("INFO"))
                .thenReturn(departement(1L, "Informatique", "INFO"));

        assertThatThrownBy(() -> departementService.createDepartement(
                new DepartementRequestDTO("Info bis", "INFO")))
                .isInstanceOf(DepartementAlreadyExistsException.class)
                .hasMessageContaining("INFO");

        verify(departementRepository, never()).save(any());
    }

    @Test
    void getDepartementByCode_trouve() {
        when(departementRepository.findByDepCode("MATH"))
                .thenReturn(departement(2L, "Mathematiques", "MATH"));

        assertThat(departementService.getDepartementByCode("MATH").getDepName())
                .isEqualTo("Mathematiques");
    }

    @Test
    void getDepartementByCode_inexistant_leveNotFound() {
        when(departementRepository.findByDepCode("XYZ")).thenReturn(null);

        assertThatThrownBy(() -> departementService.getDepartementByCode("XYZ"))
                .isInstanceOf(DepartementNotFoundException.class)
                .hasMessageContaining("XYZ");
    }

    @Test
    void getDepartementById_inexistant_leveNotFound() {
        when(departementRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> departementService.getDepartementById(99L))
                .isInstanceOf(DepartementNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void getAllDepartements_convertitChaqueEntite() {
        when(departementRepository.findAll()).thenReturn(List.of(
                departement(1L, "Informatique", "INFO"),
                departement(2L, "Physique", "PHY")));

        assertThat(departementService.getAllDepartements())
                .extracting(DepartementResponseDTO::getDepCode)
                .containsExactly("INFO", "PHY");
    }

    @Test
    void updateDepartement_memeCode_pasDeVerificationDeDoublon() {
        Departement existant = departement(1L, "Informatique", "INFO");
        when(departementRepository.findById(1L)).thenReturn(Optional.of(existant));
        when(departementRepository.save(existant)).thenReturn(existant);

        DepartementResponseDTO result = departementService.updateDepartement(1L,
                new DepartementRequestDTO("Informatique et réseaux", "INFO"));

        assertThat(result.getDepName()).isEqualTo("Informatique et réseaux");
        verify(departementRepository, never()).findByDepCode(any());
    }

    @Test
    void updateDepartement_nouveauCodeDejaPris_leveUneException() {
        when(departementRepository.findById(1L))
                .thenReturn(Optional.of(departement(1L, "Informatique", "INFO")));
        when(departementRepository.findByDepCode("PHY"))
                .thenReturn(departement(3L, "Physique", "PHY"));

        assertThatThrownBy(() -> departementService.updateDepartement(1L,
                new DepartementRequestDTO("Informatique", "PHY")))
                .isInstanceOf(DepartementAlreadyExistsException.class);

        verify(departementRepository, never()).save(any());
    }

    @Test
    void deleteDepartement_supprimeLEntiteTrouvee() {
        Departement existant = departement(1L, "Informatique", "INFO");
        when(departementRepository.findById(1L)).thenReturn(Optional.of(existant));

        departementService.deleteDepartement(1L);

        verify(departementRepository).delete(existant);
    }

    @Test
    void deleteDepartement_inexistant_leveNotFound() {
        when(departementRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> departementService.deleteDepartement(99L))
                .isInstanceOf(DepartementNotFoundException.class);

        verify(departementRepository, never()).delete(any());
    }
}
