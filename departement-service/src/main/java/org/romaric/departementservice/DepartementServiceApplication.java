package org.romaric.departementservice;

import org.romaric.departementservice.entities.Departement;
import org.romaric.departementservice.repository.DepartementRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.util.List;

@SpringBootApplication
public class DepartementServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(DepartementServiceApplication.class, args);
    }

    @Bean
    CommandLineRunner start(DepartementRepository departementRepository) {
        return args -> {
            List.of(
                    Departement.builder().depName("Informatique").depCode("INFO").build(),
                    Departement.builder().depName("Mathematiques").depCode("MATH").build(),
                    Departement.builder().depName("Physique").depCode("PHY").build()
            ).forEach(departementRepository::save);

            departementRepository.findAll().forEach(d ->
                    System.out.println(d.getId() + " - " + d.getDepCode() + " - " + d.getDepName()));
        };
    }
}
