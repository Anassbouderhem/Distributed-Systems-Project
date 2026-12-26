package net.bouderhem.anass.creditservice.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;

import java.util.List;
import java.util.Map;
@Configuration
public class SecurityConfig {

    // endpoint MCP, réservé au bot
    @Bean
    @Order(1)
    SecurityFilterChain mcpFilterChain(HttpSecurity http,
                                       @Value("${bot.service-key}") String serviceKey) throws Exception {
        return http
                .securityMatcher("/mcp", "/mcp/**")
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(new ServiceKeyFilter(serviceKey), AuthorizationFilter.class)
                .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .authorizeHttpRequests(a -> a.anyRequest().hasRole("BOT"))
                .build();
    }

    // API REST, JWT Keycloak
    @Bean
    @Order(2)
    SecurityFilterChain apiFilterChain(HttpSecurity http) throws Exception {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Map<String, Object> access = jwt.getClaimAsMap("realm_access");
            if (access == null || !(access.get("roles") instanceof List<?> roles)) {
                return List.of();
            }
            return roles.stream()
                    .<GrantedAuthority>map(r -> new SimpleGrantedAuthority("ROLE_" + r))
                    .toList();
        });

        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .requestMatchers("/error", "/actuator/health").permitAll()
                        .requestMatchers(HttpMethod.POST, "/credits").hasRole("CLIENT")
                        .requestMatchers("/credits/me/**").hasRole("CLIENT")
                        .requestMatchers("/credits/telegram/**").hasRole("CLIENT")
                        .requestMatchers(HttpMethod.GET, "/credits").hasRole("CONSEILLER")
                        .requestMatchers(HttpMethod.PUT, "/credits/*/decision").hasRole("CONSEILLER")
                        .requestMatchers(HttpMethod.GET, "/credits/stats").hasRole("CONSEILLER")
                        .anyRequest().denyAll())
                .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(converter)))
                .build();
    }
}