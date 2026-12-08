package org.romaric.teacherservice.client;

import feign.FeignException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import org.romaric.teacherservice.dto.DepartementResponseDTO;
import org.romaric.teacherservice.exceptions.DepartementNotFoundException;
import org.romaric.teacherservice.exceptions.DepartementServiceUnavailableException;
import org.springframework.cloud.client.circuitbreaker.CircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.stereotype.Component;

/**
 * Appels vers le departement-service protégés par un circuit breaker (Resilience4j).
 *
 * Fonctionnement :
 *  - FERMÉ     : les appels passent normalement ; les échecs sont comptés.
 *  - OUVERT    : trop d'échecs récents → plus aucun appel n'est envoyé pendant
 *                un délai ; on renvoie tout de suite la réponse de repli.
 *  - MI-OUVERT : après ce délai, quelques appels de test passent ; s'ils
 *                réussissent, le circuit se referme, sinon il se rouvre.
 *
 * Réglages : resilience4j.circuitbreaker.instances.departementService
 * dans application.yaml. État : /actuator/circuitbreakers et /actuator/health.
 */
@Component
public class DepartementServiceCaller {

    public static final String CIRCUIT_BREAKER_NAME = "departementService";

    private final DepartementClient departementClient;
    private final CircuitBreaker circuitBreaker;

    public DepartementServiceCaller(DepartementClient departementClient,
                                    CircuitBreakerFactory<?, ?> circuitBreakerFactory) {
        this.departementClient = departementClient;
        this.circuitBreaker = circuitBreakerFactory.create(CIRCUIT_BREAKER_NAME);
    }

    /**
     * Département complet. En cas de panne, lève une exception claire (→ HTTP 404 ou 503).
     */
    public DepartementResponseDTO getDepartementByCode(String depCode) {
        return circuitBreaker.run(
                () -> departementClient.getDepartementByCode(depCode),
                error -> {
                    // 404 : le département n'existe pas. Ce n'est pas une panne
                    // (ignoré par le circuit breaker, voir ignore-exceptions).
                    if (rootCause(error) instanceof FeignException.NotFound) {
                        throw new DepartementNotFoundException(
                                "Département introuvable avec le code " + depCode);
                    }
                    String message = rootCause(error) instanceof CallNotPermittedException
                            ? "Le departement-service est indisponible (circuit ouvert), réessayez plus tard"
                            : "Le departement-service est indisponible, réessayez plus tard";
                    throw new DepartementServiceUnavailableException(message, error);
                });
    }

    /**
     * Nom du département uniquement. Réponse de repli : null
     * (l'enseignant est renvoyé quand même, sans le nom du département).
     */
    public String getDepartementNameOrNull(String depCode) {
        if (depCode == null) {
            return null;
        }
        return circuitBreaker.run(
                () -> departementClient.getDepartementByCode(depCode).getDepName(),
                error -> null);
    }

    private static Throwable rootCause(Throwable error) {
        Throwable t = error;
        while (t.getCause() != null && t.getCause() != t
                && !(t instanceof FeignException) && !(t instanceof CallNotPermittedException)) {
            t = t.getCause();
        }
        return t;
    }
}
