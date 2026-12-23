package br.com.tastebook;

import br.com.tastebook.contas.AdminGuard;
import java.time.Duration;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.servlet.HandlerExceptionResolver;

@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
class SecurityConfig {

    private static final String ADMIN_PATHS = "/api/admin/**";
    private static final String[] PUBLIC_PATHS = {"/actuator/health/**", "/actuator/info"};
    private static final String[] API_DOCS_PATHS = {"/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**"};
    private static final List<String> CORS_METHODS = List.of(
            HttpMethod.GET.name(), HttpMethod.POST.name(), HttpMethod.PUT.name(),
            HttpMethod.PATCH.name(), HttpMethod.DELETE.name(), HttpMethod.OPTIONS.name());
    private static final List<String> CORS_HEADERS = List.of(HttpHeaders.AUTHORIZATION, HttpHeaders.CONTENT_TYPE);
    private static final List<String> CORS_EXPOSED_HEADERS = List.of(HttpHeaders.LOCATION);
    private static final Duration CORS_MAX_AGE = Duration.ofHours(1);

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            @Value("${springdoc.api-docs.enabled:false}") boolean apiDocsEnabled,
            AdminGuard adminGuard,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver exceptionResolver) throws Exception {
        return http
                .cors(Customizer.withDefaults())
                .authorizeHttpRequests(auth -> authorize(auth, apiDocsEnabled, adminGuard))
                .exceptionHandling(handling -> handling.accessDeniedHandler(problemDetailDenied(exceptionResolver)))
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(csrf -> csrf.disable())
                .build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(
            @Value("${tastebook.cors.allowed-origins}") List<String> allowedOrigins) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(allowedOrigins);
        config.setAllowedMethods(CORS_METHODS);
        config.setAllowedHeaders(CORS_HEADERS);
        config.setExposedHeaders(CORS_EXPOSED_HEADERS);
        config.setAllowCredentials(false);
        config.setMaxAge(CORS_MAX_AGE);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }

    private void authorize(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry auth,
            boolean apiDocsEnabled,
            AdminGuard adminGuard) {
        auth.requestMatchers(PUBLIC_PATHS).permitAll();
        auth.requestMatchers(ADMIN_PATHS).access((authentication, context) ->
                new AuthorizationDecision(adminGuard.isAdmin(authentication.get())));
        if (apiDocsEnabled) {
            auth.requestMatchers(API_DOCS_PATHS).permitAll();
        }
        auth.anyRequest().authenticated();
    }

    private AccessDeniedHandler problemDetailDenied(HandlerExceptionResolver exceptionResolver) {
        return (request, response, denied) -> exceptionResolver.resolveException(request, response, null, denied);
    }

}
