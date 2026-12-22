package com.example.PassDispatch.PassDispatch.security;

import com.example.PassDispatch.PassDispatch.repository.BankRepository;
import com.example.PassDispatch.PassDispatch.util.ApiKeyGenerator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

        private final KeycloakJwtAuthenticationConverter jwtAuthenticationConverter;
        private final BankRepository bankRepository;
        private final ApiKeyGenerator apiKeyGenerator;
        private final ObjectMapper objectMapper;

        @Value("${app.cors.allowed-origins:http://localhost:5173}")
        private List<String> allowedOrigins;

        public SecurityConfig(
                        KeycloakJwtAuthenticationConverter jwtAuthenticationConverter,
                        BankRepository bankRepository,
                        ApiKeyGenerator apiKeyGenerator,
                        ObjectMapper objectMapper) {
                this.jwtAuthenticationConverter = jwtAuthenticationConverter;
                this.bankRepository = bankRepository;
                this.apiKeyGenerator = apiKeyGenerator;
                this.objectMapper = objectMapper;
        }

        @Bean
        public SecurityErrorResponder securityErrorResponder() {
                return new SecurityErrorResponder(objectMapper);
        }

        @Bean
        public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
                SecurityErrorResponder errorResponder = securityErrorResponder();
                BankApiKeyAuthFilter bankApiKeyAuthFilter = new BankApiKeyAuthFilter(
                                bankRepository,
                                apiKeyGenerator,
                                errorResponder);

                http
                                .csrf(AbstractHttpConfigurer::disable)
                                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                                .authorizeHttpRequests(auth -> auth
                                                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                                                // ECS / ALB health check endpoint
                                                .requestMatchers(HttpMethod.GET, "/actuator/health", "/actuator/health/**").permitAll()
                                                // Courier webhook endpoints: authenticated via HMAC-SHA256 signature
                                                // headers
                                                .requestMatchers(HttpMethod.POST, "/webhooks/dhl", "/webhooks/bluedart")
                                                .permitAll()
                                                // Bank API endpoints: strictly ROLE_BANK_API (never callable by
                                                // Platform Admin)
                                                .requestMatchers(HttpMethod.POST, "/dispatch-order").hasRole("BANK_API")
                                                .requestMatchers(HttpMethod.GET, "/dispatch-order/{id}")
                                                .hasRole("BANK_API")
                                                // Platform endpoints: strictly non-BANK_API authenticated users / ADMIN
                                                .requestMatchers(HttpMethod.GET, "/**")
                                                .access((authentication, context) -> {
                                                        Authentication authn = authentication.get();
                                                        boolean allowed = authn != null
                                                                        && authn.isAuthenticated()
                                                                        && !(authn instanceof AnonymousAuthenticationToken)
                                                                        && authn.getAuthorities().stream()
                                                                                        .noneMatch(a -> "ROLE_BANK_API"
                                                                                                        .equals(a.getAuthority()));
                                                        return new AuthorizationDecision(allowed);
                                                })
                                                .requestMatchers(HttpMethod.POST, "/**").hasRole("ADMIN")
                                                .requestMatchers(HttpMethod.PUT, "/**").hasRole("ADMIN")
                                                .requestMatchers(HttpMethod.PATCH, "/**").hasRole("ADMIN")
                                                .requestMatchers(HttpMethod.DELETE, "/**").hasRole("ADMIN")
                                                .anyRequest().authenticated())
                                .addFilterBefore(bankApiKeyAuthFilter, BearerTokenAuthenticationFilter.class)
                                .oauth2ResourceServer(oauth2 -> oauth2
                                                .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter))
                                                .authenticationEntryPoint(errorResponder))
                                .exceptionHandling(ex -> ex
                                                .authenticationEntryPoint(errorResponder)
                                                .accessDeniedHandler(errorResponder));

                return http.build();
        }

        @Bean
        public CorsConfigurationSource corsConfigurationSource() {
                CorsConfiguration config = new CorsConfiguration();
                config.setAllowedOrigins(allowedOrigins);
                config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
                config.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-API-Key", "X-Request-Id"));
                config.setAllowCredentials(true);

                UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
                source.registerCorsConfiguration("/**", config);
                return source;
        }
}
