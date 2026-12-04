package org.romaric.departementservice.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Propriétés "author.*" de application.yaml :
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
