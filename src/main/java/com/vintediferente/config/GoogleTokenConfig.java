
package com.vintediferente.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

@Configuration
public class GoogleTokenConfig {

    @Value("${google.client-id}")
    private String clientId;

    @Bean
    public JwtDecoder googleJwtDecoder() {

        NimbusJwtDecoder decoder = NimbusJwtDecoder
            .withJwkSetUri("https://www.googleapis.com/oauth2/v3/certs")
            .build();

        OAuth2TokenValidator<Jwt> validadorEmissor = jwt -> {
            String emissor = jwt.getIssuer() != null
                ? jwt.getIssuer().toString()
                : "";

            if (emissor.equals("https://accounts.google.com")
                || emissor.equals("accounts.google.com")) {
                return OAuth2TokenValidatorResult.success();
            }

            return OAuth2TokenValidatorResult.failure(
                new OAuth2Error(
                    "invalid_token",
                    "Emissor do token não reconhecido.",
                    null
                )
            );
        };

        OAuth2TokenValidator<Jwt> validadorAudiencia = jwt -> {
            if (jwt.getAudience().contains(clientId)) {
                return OAuth2TokenValidatorResult.success();
            }

            return OAuth2TokenValidatorResult.failure(
                new OAuth2Error(
                    "invalid_token",
                    "O token não pertence a este aplicativo.",
                    null
                )
            );
        };

        OAuth2TokenValidator<Jwt> validadores =
            new DelegatingOAuth2TokenValidator<>(
                new JwtTimestampValidator(),
                validadorEmissor,
                validadorAudiencia
            );

        decoder.setJwtValidator(validadores);

        return decoder;
    }
}
