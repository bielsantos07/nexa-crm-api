package com.nexa.crm.security;

import com.nexa.crm.exceptions.ApiException;
import com.nexa.crm.models.Perfil;
import com.nexa.crm.models.Usuario;
import com.nexa.crm.repositories.UsuarioRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class Acesso {
    private final UsuarioRepository usuarios;

    public Acesso(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    public Sessao sessaoAtual() {
        var autenticacao = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacao == null || !(autenticacao.getPrincipal() instanceof Sessao sessao)) {
            throw ApiException.naoAutenticado("Faça login para continuar.");
        }
        return sessao;
    }

    public Usuario usuarioAtual() {
        var sessao = sessaoAtual();
        return usuarios.buscar(sessao.id())
            .orElseThrow(() -> ApiException.naoAutenticado("A conta da sessão não está mais disponível."));
    }

    public Usuario administrador() {
        Usuario usuario = usuarioAtual();
        if (usuario.getPerfil() != Perfil.ADMINISTRADOR) {
            throw ApiException.proibido("Esta operação é restrita a administradores.");
        }
        return usuario;
    }
}
