package io.github.alfredorueda.hexastock.bootstrap;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import jakarta.servlet.DispatcherType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.keygen.KeyGenerators;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.web.SecurityFilterChain;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;

/**
 * Who may call the API, and the keys that prove it.
 *
 * <p>Everything needs an access token except signing in, its three companions and the API
 * documentation. A new endpoint is therefore closed until somebody opens it here. Spring
 * Security itself also answers {@code /.well-known/oauth-protected-resource}, a public note
 * about how to send a token.</p>
 *
 * <p>Whether a user may see one particular portfolio is not decided here. That is a rule
 * of the portfolio use cases, which know who the owner is.</p>
 */
@Configuration
@OpenAPIDefinition(info = @Info(title = "HexaStock", version = "0.0.1-SNAPSHOT"),
        security = @SecurityRequirement(name = "accessToken"))
@SecurityScheme(name = "accessToken", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class SecurityConfig {

    private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

    private static final int MIN_KEY_BYTES = 32;
    private static final int NEW_KEY_BYTES = 48;

    /** The rules for HTTP requests. A test that starts the use cases without a web server has none. */
    @Bean
    @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
    SecurityFilterChain apiSecurity(HttpSecurity http, SecurityProblems problems) throws Exception {
        return http
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Another site cannot make a browser send the Authorization header, and the refresh
                // cookie is SameSite=Strict, so there is no request for a CSRF token to protect.
                .csrf(AbstractHttpConfigurer::disable)
                // Signing out is POST /api/auth/sign-out. Spring's own /logout would answer without a token.
                .logout(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(requests -> requests
                        // The error page describes a request that has already passed these checks.
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/sign-in",
                                "/api/auth/refresh", "/api/auth/sign-out").permitAll()
                        .requestMatchers("/api-docs/**", "/api-docs.yaml", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(server -> server
                        .jwt(jwt -> { })
                        .authenticationEntryPoint(problems)
                        .accessDeniedHandler(problems))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(problems)
                        .accessDeniedHandler(problems))
                .build();
    }

    /** bcrypt today; the prefix that Spring stores with each hash allows a stronger algorithm later. */
    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    /**
     * The same application signs and checks the tokens, so one secret key is enough.
     *
     * <p>Without a configured key, each run makes a new one. It is just as hard to guess, but
     * nobody else knows it: a restart, or a second copy of the application, rejects the access
     * tokens that this one has signed.</p>
     */
    @Bean
    SecretKey signingKey(@Value("${hexastock.security.signing-key}") String base64) {
        if (base64.isBlank()) {
            log.warn("HEXASTOCK_SIGNING_KEY is not set: this run signs access tokens with a new random key");
            return new SecretKeySpec(KeyGenerators.secureRandom(NEW_KEY_BYTES).generateKey(), "HmacSHA256");
        }
        return new SecretKeySpec(decode(base64), "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey signingKey) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(signingKey));
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKey signingKey, @Value("${hexastock.security.issuer}") String issuer) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(signingKey).macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(issuer));
        return decoder;
    }

    private static byte[] decode(String base64) {
        byte[] key;
        try {
            key = Base64.getDecoder().decode(base64.strip());
        } catch (IllegalArgumentException e) {
            key = new byte[0];
        }
        if (key.length < MIN_KEY_BYTES) {
            throw new IllegalStateException("HEXASTOCK_SIGNING_KEY must hold at least " + MIN_KEY_BYTES
                    + " random bytes in Base64. Create one with: openssl rand -base64 48");
        }
        return key;
    }
}
