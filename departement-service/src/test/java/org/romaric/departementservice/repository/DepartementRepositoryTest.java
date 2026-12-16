package org.romaric.departementservice.repository;

import org.junit.jupiter.api.Test;
import org.romaric.departementservice.entities.Departement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Test du repository sur une vraie base H2 en mémoire (@DataJpaTest).
 * Chaque test est annulé (rollback) à la fin : les tests ne se gênent pas.
 */
@DataJpaTest(properties = "spring.cloud.config.enabled=false")
class DepartementRepositoryTest {

    @Autowired
    private DepartementRepository departementRepository;

    @Test
    void findByDepCode_trouveLeDepartement() {
        departementRepository.save(Departement.builder().depName("Chimie").depCode("CHIM").build());

        Departement found = departementRepository.findByDepCode("CHIM");

        assertThat(found).isNotNull();
        assertThat(found.getId()).isNotNull();
        assertThat(found.getDepName()).isEqualTo("Chimie");
    }

    @Test
    void findByDepCode_inexistant_renvoieNull() {
        assertThat(departementRepository.findByDepCode("INCONNU")).isNull();
    }
}
