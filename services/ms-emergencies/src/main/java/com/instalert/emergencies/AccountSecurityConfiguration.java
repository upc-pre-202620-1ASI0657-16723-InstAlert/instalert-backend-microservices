package com.instalert.emergencies;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.client.RestClient;
import org.springframework.web.cors.*;
import org.springframework.web.filter.OncePerRequestFilter;

/** Transition adapter: only Account can resolve identities; no local IAM table access. */
@Configuration
public class AccountSecurityConfiguration {
  public record AccountPrincipal(String accountId, long referenceId, List<String> roles) {}

  @Bean
  SecurityFilterChain accountSecurity(
      HttpSecurity http,
      @Value("${account.service.url:http://localhost:8081}") String accountUrl,
      @Value("${app.cors.origins:http://localhost:4200}") String origins,
      @Value("${notifications.internal-key:}") String internalKey)
      throws Exception {
    var factory = new SimpleClientHttpRequestFactory();
    factory.setConnectTimeout(2000);
    factory.setReadTimeout(3000);
    var resilience =
        new com.instalert.chassis.ResilientExecutor(
            Integer.parseInt(System.getenv().getOrDefault("ACCOUNT_FAILURE_THRESHOLD", "3")),
            java.time.Duration.ofMillis(
                Long.parseLong(
                    System.getenv().getOrDefault("ACCOUNT_CIRCUIT_COOLDOWN_MS", "2000"))),
            Integer.parseInt(System.getenv().getOrDefault("ACCOUNT_MAX_CONCURRENCY", "16")));
    var client = RestClient.builder().baseUrl(accountUrl).requestFactory(factory).build();
    var cors = new CorsConfiguration();
    cors.setAllowedOrigins(Arrays.asList(origins.split(",")));
    cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
    cors.setAllowedHeaders(
        List.of("Authorization", "Content-Type", "X-Correlation-ID", "Idempotency-Key"));
    var source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", cors);
    return http.csrf(AbstractHttpConfigurer::disable)
        .cors(c -> c.configurationSource(source))
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .exceptionHandling(
            e ->
                e.authenticationEntryPoint((req, res, ex) -> res.sendError(401))
                    .accessDeniedHandler((req, res, ex) -> res.sendError(403)))
        .authorizeHttpRequests(
            a ->
                a.dispatcherTypeMatchers(DispatcherType.ERROR)
                    .permitAll()
                    .requestMatchers(
                        "/api/v1/users/**", "/api/v1/authentication/**", "/api/v1/account/**")
                    .denyAll()
                    .requestMatchers("/api/v1/emergencies/internal/**")
                    .hasAuthority("SERVICE_EMERGENCIES")
                    .requestMatchers("/swagger-ui/**", "/v3/api-docs/**", "/actuator/health/**")
                    .permitAll()
                    .anyRequest()
                    .authenticated())
        .addFilterBefore(
            new OncePerRequestFilter() {
              @Override
              protected void doFilterInternal(
                  HttpServletRequest req, HttpServletResponse res, FilterChain chain)
                  throws ServletException, IOException {
                if (req.getRequestURI().startsWith("/api/v1/emergencies/internal/monitoring/")) {
                  String supplied = req.getHeader("X-Notification-Key");
                  if (internalKey.length() < 32
                      || supplied == null
                      || !java.security.MessageDigest.isEqual(
                          internalKey.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                          supplied.getBytes(java.nio.charset.StandardCharsets.UTF_8))) {
                    res.sendError(401);
                    return;
                  }
                  SecurityContextHolder.getContext()
                      .setAuthentication(
                          new UsernamePasswordAuthenticationToken(
                              "emergencies",
                              null,
                              List.of(new SimpleGrantedAuthority("SERVICE_EMERGENCIES"))));
                  chain.doFilter(req, res);
                  return;
                }
                String token = req.getHeader("Authorization");
                if (token != null && token.startsWith("Bearer ")) {
                  try {
                    var principal =
                        resilience.execute(
                            () ->
                                client
                                    .get()
                                    .uri("/api/v1/account/session")
                                    .header("Authorization", token)
                                    .retrieve()
                                    .body(AccountPrincipal.class),
                            error ->
                                !(error
                                    instanceof
                                    org.springframework.web.client.HttpClientErrorException));
                    if (principal != null
                        && principal.accountId() != null
                        && principal.referenceId() > 0
                        && principal.roles() != null) {
                      var auth =
                          new UsernamePasswordAuthenticationToken(
                              principal,
                              null,
                              principal.roles().stream().map(SimpleGrantedAuthority::new).toList());
                      SecurityContextHolder.getContext().setAuthentication(auth);
                    }
                  } catch (org.springframework.web.client.HttpClientErrorException e) {
                    SecurityContextHolder.clearContext();
                  } catch (Exception e) {
                    res.sendError(503, "Account validation unavailable");
                    return;
                  }
                }
                chain.doFilter(req, res);
              }
            },
            UsernamePasswordAuthenticationFilter.class)
        .build();
  }
}
