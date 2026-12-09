package lesson.jwks;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableConfigurationProperties(OrdersSecurity.TokenSettings.class)
class OrdersSecurity {
    @Bean
    SecurityFilterChain ordersFilter(HttpSecurity http) throws Exception {
        return http
                .sessionManagement(sessions ->
                        sessions.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(requests -> requests.anyRequest().authenticated())
                .oauth2ResourceServer(server -> server.jwt(Customizer.withDefaults()))
                .build();
    }

    @Bean
    JwtDecoder ordersDecoder(TokenSettings settings) {
        var decoder = NimbusJwtDecoder
                .withJwkSetUri(settings.jwksUri().toString())
                .jwsAlgorithm(SignatureAlgorithm.RS256)
                .build();

        var issuerAndTimes = JwtValidators.createDefaultWithIssuer(settings.issuer());
        var audience = new JwtClaimValidator<List<String>>(
                "aud", values -> values != null && values.contains(settings.audience()));
        var expiration = new JwtClaimValidator<Instant>("exp", Objects::nonNull);
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<Jwt>(
                issuerAndTimes, audience, expiration));
        return decoder;
    }

    @ConfigurationProperties("lesson.token")
    record TokenSettings(URI jwksUri, String issuer, String audience) {
    }
}
