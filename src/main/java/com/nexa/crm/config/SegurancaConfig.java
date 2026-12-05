package com.nexa.crm.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nexa.crm.dto.Api.Erro;
import com.nexa.crm.repositories.UsuarioRepository;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class SegurancaConfig {
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    AuthenticationManager authenticationManager(UsuarioRepository usuarios, PasswordEncoder passwordEncoder) {
        UserDetailsService detalhes = email -> usuarios.porEmail(email)
            .map(usuario -> User.withUsername(usuario.getEmail()).password(usuario.getSenhaHash())
                .roles(usuario.getPerfil().name()).build())
            .orElseThrow(() -> new UsernameNotFoundException("Usuário não encontrado."));
        var provider = new DaoAuthenticationProvider(detalhes);
        provider.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(provider);
    }

    @Bean
    HttpSessionSecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    HttpSessionCsrfTokenRepository csrfTokenRepository() {
        return new HttpSessionCsrfTokenRepository();
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, HttpSessionSecurityContextRepository sessoes,
                                           HttpSessionCsrfTokenRepository csrf, ObjectMapper json,
                                           CorsConfigurationSource corsConfigurationSource) throws Exception {
        return http.cors(cors -> cors.configurationSource(corsConfigurationSource))
            .csrf(config -> config.csrfTokenRepository(csrf))
            .securityContext(config -> config.securityContextRepository(sessoes))
            .logout(config -> config.disable())
            .requestCache(config -> config.disable())
            .authorizeHttpRequests(config -> config
                .requestMatchers(HttpMethod.GET, "/auth/csrf").permitAll()
                .requestMatchers(HttpMethod.POST, "/auth/login").permitAll()
                .anyRequest().authenticated())
            .exceptionHandling(config -> config
                .authenticationEntryPoint((request, response, erro) ->
                    responder(response, json, 401, "NAO_AUTENTICADO", "Faça login para continuar."))
                .accessDeniedHandler((request, response, erro) -> {
                    if (erro instanceof CsrfException) {
                        responder(response, json, 403, "CSRF_INVALIDO", "Obtenha um token CSRF válido em /auth/csrf.");
                    } else {
                        responder(response, json, 403, "ACESSO_NEGADO", "Você não tem permissão para esta operação.");
                    }
                }))
            .build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        var config = new CorsConfiguration();
        config.setAllowedOrigins(List.of("http://localhost:5173"));
        config.setAllowCredentials(true);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Content-Type", "X-CSRF-TOKEN"));
        config.setExposedHeaders(List.of("Content-Disposition", "Location"));
        var origem = new UrlBasedCorsConfigurationSource();
        origem.registerCorsConfiguration("/**", config);
        return origem;
    }

    private static void responder(HttpServletResponse response, ObjectMapper json, int status,
                                  String codigo, String mensagem) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        json.writeValue(response.getOutputStream(), new Erro(codigo, mensagem, Map.of()));
    }
}
