package io.github.alfredorueda.hexastock;

import io.github.alfredorueda.hexastock.bootstrap.SecurityConfig;
import io.github.alfredorueda.hexastock.bootstrap.SecurityProblems;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Puts the real security rules in front of the controller of a {@code @WebMvcTest}.
 *
 * <p>A web slice does not load the {@code bootstrap} package. Without this annotation it
 * would test the controller behind Spring Boot's default rules, not behind ours.</p>
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@Import({SecurityConfig.class, SecurityProblems.class})
@TestPropertySource(properties = "hexastock.security.signing-key=${random.value}${random.value}")
public @interface WithApiSecurity {
}
