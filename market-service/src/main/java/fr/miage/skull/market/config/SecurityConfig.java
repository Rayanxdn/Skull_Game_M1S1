package fr.miage.skull.market.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

/**
 * Hypothèses sur le jeton (alignées sur player-service) :
 * JWT HS256, HS384 ou HS512 signé avec JWT_SECRET selon la longueur du secret.
 * "sub" = email du joueur, claim "id" = identifiant du joueur (Long).
 * Claim "roles" = ["USER"], ["PLAYER"], ["ADMIN"] ou ["SERVICE"].
 * Pour un microservice, "sub" = nom du service.
 */
@Configuration
public class SecurityConfig {

    @Value("${skull.jwt.secret}")
    private String secret;

    @Bean
    public JwtDecoder jwtDecoder() {

        byte[] secretBytes = secret.getBytes(StandardCharsets.UTF_8);

        if (secretBytes.length < 32) {
            throw new IllegalStateException(
                    "Le secret JWT doit contenir au moins 32 octets"
            );
        }

        MacAlgorithm algorithm;
        String keyAlgorithm;

        if (secretBytes.length >= 64) {
            algorithm = MacAlgorithm.HS512;
            keyAlgorithm = "HmacSHA512";
        } else if (secretBytes.length >= 48) {
            algorithm = MacAlgorithm.HS384;
            keyAlgorithm = "HmacSHA384";
        } else {
            algorithm = MacAlgorithm.HS256;
            keyAlgorithm = "HmacSHA256";
        }

        SecretKeySpec key = new SecretKeySpec(secretBytes, keyAlgorithm);

        return NimbusJwtDecoder.withSecretKey(key)
                .macAlgorithm(algorithm)
                .build();
    }

    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() {
        var authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName("roles");
        authorities.setAuthorityPrefix("ROLE_");

        var converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);

        return converter;
    }

    @Bean
    SecurityFilterChain filterChain(
            HttpSecurity http,
            JwtDecoder decoder,
            JwtAuthenticationConverter converter
    ) throws Exception {

        http.csrf(AbstractHttpConfigurer::disable) // API stateless, jeton en en-tête

                .sessionManagement(s -> s.sessionCreationPolicy(
                        SessionCreationPolicy.STATELESS
                ))

                .authorizeHttpRequests(auth -> auth

                        // Routes publiques
                        .requestMatchers(
                                "/error",
                                "/ping",
                                "/api/v1/features",
                                "/swagger-ui.html",
                                "/swagger-ui/**",
                                "/v3/api-docs",
                                "/v3/api-docs/**"
                        ).permitAll()

                        // Joueurs et microservices
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/market/themes/available"
                        ).hasAnyRole("USER", "PLAYER", "ADMIN", "SERVICE")

                        // Joueurs uniquement
                        .requestMatchers("/api/v1/market/**")
                        .hasAnyRole("USER", "PLAYER", "ADMIN")

                        // Protection des autres routes
                        .anyRequest().denyAll()
                )

                .oauth2ResourceServer(o -> o.jwt(j -> j
                        .decoder(decoder)
                        .jwtAuthenticationConverter(converter)
                ));

        return http.build();
    }
}