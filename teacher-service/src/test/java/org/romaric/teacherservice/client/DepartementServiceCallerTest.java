package org.romaric.teacherservice.client;

import feign.FeignException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.romaric.teacherservice.dto.DepartementResponseDTO;
import org.romaric.teacherservice.exceptions.DepartementNotFoundException;
import org.romaric.teacherservice.exceptions.DepartementServiceUnavailableException;
import org.springframework.cloud.client.circuitbreaker.CircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;

import java.util.function.Function;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

/**
 * Tests des réponses de repli (fallback) du circuit breaker.
 * Le vrai circuit breaker est remplacé par une version simple qui appelle
 * le fallback dès que l'appel échoue : on teste ainsi NOTRE logique de repli.
 */
class DepartementServiceCallerTest {

    private DepartementClient departementClient;
    private DepartementServiceCaller caller;

    @BeforeEach
    void setUp() {
        departementClient = mock(DepartementClient.class);

        CircuitBreaker simpleCircuitBreaker = new CircuitBreaker() {
            @Override
            public <T> T run(Supplier<T> toRun, Function<Throwable, T> fallback) {
                try {
                    return toRun.get();
                } catch (Throwable error) {
                    return fallback.apply(error);
                }
            }
        };
        CircuitBreakerFactory<?, ?> factory = mock(CircuitBreakerFactory.class);
        when(factory.create(DepartementServiceCaller.CIRCUIT_BREAKER_NAME)).thenReturn(simpleCircuitBreaker);

        caller = new DepartementServiceCaller(departementClient, factory);
    }

    @Test
    void getDepartementByCode_succes() {
        when(departementClient.getDepartementByCode("INFO"))
                .thenReturn(new DepartementResponseDTO(1L, "Informatique", "INFO"));

        assertThat(caller.getDepartementByCode("INFO").getDepName()).isEqualTo("Informatique");
    }

    @Test
    void getDepartementByCode_404_leveDepartementNotFound() {
        when(departementClient.getDepartementByCode("XYZ")).thenThrow(mock(FeignException.NotFound.class));

        assertThatThrownBy(() -> caller.getDepartementByCode("XYZ"))
                .isInstanceOf(DepartementNotFoundException.class)
                .hasMessageContaining("XYZ");
    }

    @Test
    void getDepartementByCode_servicEnPanne_leveServiceUnavailable() {
        when(departementClient.getDepartementByCode("INFO"))
                .thenThrow(new RuntimeException("Connection refused"));

        assertThatThrownBy(() -> caller.getDepartementByCode("INFO"))
                .isInstanceOf(DepartementServiceUnavailableException.class)
                .hasMessageNotContaining("circuit ouvert");
    }

    @Test
    void getDepartementByCode_circuitOuvert_leveServiceUnavailableAvecMessageClair() {
        when(departementClient.getDepartementByCode("INFO"))
                .thenThrow(mock(CallNotPermittedException.class));

        assertThatThrownBy(() -> caller.getDepartementByCode("INFO"))
                .isInstanceOf(DepartementServiceUnavailableException.class)
                .hasMessageContaining("circuit ouvert");
    }

    @Test
    void getDepartementNameOrNull_succes() {
        when(departementClient.getDepartementByCode("PHY"))
                .thenReturn(new DepartementResponseDTO(3L, "Physique", "PHY"));

        assertThat(caller.getDepartementNameOrNull("PHY")).isEqualTo("Physique");
    }

    @Test
    void getDepartementNameOrNull_erreur_renvoieNull() {
        when(departementClient.getDepartementByCode("INFO"))
                .thenThrow(new RuntimeException("Connection refused"));

        assertThat(caller.getDepartementNameOrNull("INFO")).isNull();
    }

    @Test
    void getDepartementNameOrNull_codeNull_aucunAppel() {
        assertThat(caller.getDepartementNameOrNull(null)).isNull();
        verifyNoInteractions(departementClient);
    }
}
