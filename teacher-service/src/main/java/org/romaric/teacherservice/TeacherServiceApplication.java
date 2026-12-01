package org.romaric.teacherservice;

import org.romaric.teacherservice.entities.Teacher;
import org.romaric.teacherservice.repository.TeacherRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;

import java.util.List;

@SpringBootApplication
@EnableFeignClients   // active la détection des interfaces @FeignClient
public class TeacherServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(TeacherServiceApplication.class, args);
    }

    @Bean
    CommandLineRunner start(TeacherRepository teacherRepository) {
        return args -> {
            List.of(
                    Teacher.builder().firstName("Jean").lastName("Dupont").depCode("INFO").build(),
                    Teacher.builder().firstName("Marie").lastName("Curie").depCode("PHY").build(),
                    Teacher.builder().firstName("Albert").lastName("Einstein").depCode("MATH").build()
            ).forEach(teacherRepository::save);

            teacherRepository.findAll().forEach(t ->
                    System.out.println(t.getId() + " - " + t.getFirstName() + " " + t.getLastName()));
        };
    }

}
