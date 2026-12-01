package org.romaric.teacherservice.client;

import org.romaric.teacherservice.dto.DepartementResponseDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Client HTTP vers le departement-service.
 * On déclare juste l'interface : Spring Cloud OpenFeign génère l'implémentation.
 *
 * "url" vient de application.yaml (departement-service.url).
 * Quand Eureka sera activé, on pourra retirer "url" : Feign trouvera le service par son "name".
 */
@FeignClient(name = "departement-service", url = "${departement-service.url}")
public interface DepartementClient {

    @GetMapping("/api/departements/code/{depCode}")
    DepartementResponseDTO getDepartementByCode(@PathVariable("depCode") String depCode);
}
