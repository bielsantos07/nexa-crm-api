package com.nexa.crm.services;

import com.nexa.crm.dto.UsuariosDto.Login;
import com.nexa.crm.dto.UsuariosDto.UsuarioDados;
import com.nexa.crm.exceptions.ApiException;
import com.nexa.crm.models.Usuario;
import com.nexa.crm.repositories.UsuarioRepository;
import com.nexa.crm.security.Acesso;
import com.nexa.crm.security.Sessao;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final AuthenticationManager autenticador;
    private final UsuarioRepository usuarios;
    private final Acesso acesso;
    private final Auditoria auditoria;

    public AuthService(AuthenticationManager autenticador, UsuarioRepository usuarios, Acesso acesso, Auditoria auditoria) {
        this.autenticador = autenticador;
        this.usuarios = usuarios;
        this.acesso = acesso;
        this.auditoria = auditoria;
    }

    @Transactional(readOnly = true, noRollbackFor = ApiException.class)
    public UsuarioDados autenticar(Login dados) {
        String email = UsuarioService.normalizarEmail(dados.email());
        try {
            if (!UsuarioService.senhaCompativel(dados.senha())) {
                throw new BadCredentialsException("Senha inválida.");
            }
            var autenticacao = autenticador.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(email, dados.senha()));
            Usuario usuario = usuarios.porEmail(autenticacao.getName())
                .orElseThrow(() -> new BadCredentialsException("Usuário indisponível."));
            auditoria.registrar(usuario, "LOGIN");
            return UsuarioDados.de(usuario);
        } catch (BadCredentialsException erro) {
            auditoria.registrar(0, email, "LOGIN_RECUSADO");
            throw ApiException.naoAutenticado("E-mail ou senha inválidos.");
        }
    }

    public UsuarioDados usuarioAtual() {
        return UsuarioDados.de(acesso.usuarioAtual());
    }

    public void registrarLogout() {
        Sessao sessao = acesso.sessaoAtual();
        auditoria.registrar(sessao.id(), sessao.email(), "LOGOUT");
    }
}
