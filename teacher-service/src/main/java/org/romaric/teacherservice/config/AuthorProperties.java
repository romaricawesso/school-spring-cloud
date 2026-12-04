package org.romaric.teacherservice.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Propriétés "author.*" (fournies par le Config Server, valeurs de secours
 * dans application.yaml) :
 *   author:
 *     name: ...
 *     email: ...
 */
@Data
@Component
@ConfigurationProperties(prefix = "author")
public class AuthorProperties {
    private String name;
    private String email;
}
