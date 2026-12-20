package ma.enset.creditservice.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .headers(h -> h.frameOptions(f -> f.sameOrigin()))   // console H2
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**",
                                 "/h2-console/**", "/actuator/health/**").permitAll()
                // droits appliqués côté serveur
                // l'outil MCP de dépôt n'est appelable que par le chatbot (compte de service)
                .requestMatchers("/mcp", "/mcp/**").hasRole("BOT")
                .requestMatchers("/api/dashboard", "/api/dashboard/**").hasRole("ADVISOR")
                .requestMatchers("/api/telegram/link/confirm", "/api/telegram/link/by-chat/*").hasRole("BOT")
                .requestMatchers("/api/telegram/link-code", "/api/telegram/link").hasRole("CLIENT")
                .requestMatchers(HttpMethod.POST, "/api/credits").hasRole("CLIENT")
                .requestMatchers(HttpMethod.PUT, "/api/credits/*/decision").hasRole("ADVISOR")
                .requestMatchers("/api/credits", "/api/credits/**").hasAnyRole("CLIENT", "ADVISOR")
                .anyRequest().authenticated())
            .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtConverter())));
        return http.build();
    }

    /** realm_access.roles (Keycloak) -> ROLE_CLIENT / ROLE_ADVISOR ; le nom de l'utilisateur = preferred_username */
    @Bean
    JwtAuthenticationConverter jwtConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setPrincipalClaimName("preferred_username");
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            List<GrantedAuthority> authorities = new ArrayList<>();
            Map<String, Object> realmAccess = jwt.getClaim("realm_access");
            if (realmAccess != null && realmAccess.get("roles") instanceof Collection<?> roles) {
                for (Object role : roles) {
                    authorities.add(new SimpleGrantedAuthority("ROLE_" + role));
                }
            }
            return authorities;
        });
        return converter;
    }
}
