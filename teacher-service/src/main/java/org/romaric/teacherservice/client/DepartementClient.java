package org.romaric.teacherservice.client;

import org.romaric.teacherservice.dto.DepartementResponseDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Client HTTP vers le departement-service.
 * On déclare juste l'interface : Spring Cloud OpenFeign génère l'implémentation.
 *
 * Pas d'URL en dur : Feign demande à Eureka où se trouve "departement-service"
 * (nom défini par spring.application.name) et répartit les appels entre ses instances.
 */
@FeignClient(name = "departement-service")
public interface DepartementClient {

    @GetMapping("/api/departements/code/{depCode}")
    DepartementResponseDTO getDepartementByCode(@PathVariable("depCode") String depCode);
}
