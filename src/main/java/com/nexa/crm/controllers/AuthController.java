package com.nexa.crm.controllers;

import com.nexa.crm.dto.Api;
import com.nexa.crm.dto.Api.Resposta;
import com.nexa.crm.dto.UsuariosDto.Login;
import com.nexa.crm.dto.UsuariosDto.UsuarioDados;
import com.nexa.crm.security.Sessao;
import com.nexa.crm.services.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {
    private final AuthService auth;
    private final HttpSessionSecurityContextRepository sessoes;
    private final HttpSessionCsrfTokenRepository csrf;

    public AuthController(AuthService auth, HttpSessionSecurityContextRepository sessoes, HttpSessionCsrfTokenRepository csrf) {
        this.auth = auth;
        this.sessoes = sessoes;
        this.csrf = csrf;
    }

    @GetMapping("/csrf")
    public Resposta<TokenCsrf> csrf(CsrfToken token) {
        return Api.resposta(new TokenCsrf(token.getHeaderName(), token.getToken()));
    }

    @PostMapping("/login")
    public Resposta<UsuarioDados> login(@Valid @RequestBody Login dados, HttpServletRequest request,
                                        HttpServletResponse response) {
        UsuarioDados usuario = auth.autenticar(dados);
        request.getSession(true);
        request.changeSessionId();
        csrf.saveToken(null, request, response);
        var sessao = new Sessao(usuario.id(), usuario.email());
        var autoridade = new SimpleGrantedAuthority("ROLE_" + usuario.perfil().name());
        var autenticacao = UsernamePasswordAuthenticationToken.authenticated(sessao, null, List.of(autoridade));
        var contexto = SecurityContextHolder.createEmptyContext();
        contexto.setAuthentication(autenticacao);
        SecurityContextHolder.setContext(contexto);
        sessoes.saveContext(contexto, request, response);
        return Api.resposta(usuario);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        auth.registrarLogout();
        var logout = new SecurityContextLogoutHandler();
        logout.setSecurityContextRepository(sessoes);
        logout.logout(request, response, SecurityContextHolder.getContext().getAuthentication());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public Resposta<UsuarioDados> me() {
        return Api.resposta(auth.usuarioAtual());
    }

    public record TokenCsrf(String cabecalho, String token) {}
}
