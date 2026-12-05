package com.nexa.crm.services;

import com.nexa.crm.dto.UsuariosDto.Cadastro;
import com.nexa.crm.dto.UsuariosDto.Edicao;
import com.nexa.crm.dto.UsuariosDto.UsuarioDados;
import com.nexa.crm.exceptions.ApiException;
import com.nexa.crm.models.Perfil;
import com.nexa.crm.models.Usuario;
import com.nexa.crm.repositories.OportunidadeRepository;
import com.nexa.crm.repositories.UsuarioRepository;
import com.nexa.crm.security.Acesso;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsuarioService {
    private final UsuarioRepository usuarios;
    private final OportunidadeRepository oportunidades;
    private final PasswordEncoder senhas;
    private final Acesso acesso;
    private final Auditoria auditoria;

    public UsuarioService(UsuarioRepository usuarios, OportunidadeRepository oportunidades,
                          PasswordEncoder senhas, Acesso acesso, Auditoria auditoria) {
        this.usuarios = usuarios;
        this.oportunidades = oportunidades;
        this.senhas = senhas;
        this.acesso = acesso;
        this.auditoria = auditoria;
    }

    public List<UsuarioDados> listar() {
        acesso.administrador();
        return usuarios.listar().stream().map(UsuarioDados::de).toList();
    }

    public UsuarioDados obter(long id) {
        acesso.administrador();
        return UsuarioDados.de(buscar(id));
    }

    @Transactional
    public UsuarioDados cadastrar(Cadastro dados) {
        Usuario administrador = acesso.administrador();
        String email = normalizarEmail(dados.email());
        verificarEmail(email, 0);
        long id = usuarios.inserir(dados.nome().strip(), email, codificar(dados.senha()), dados.perfil());
        auditoria.registrar(administrador, "USUARIO_CADASTRADO id=" + id);
        return UsuarioDados.de(buscar(id));
    }

    @Transactional
    public UsuarioDados atualizar(long id, Edicao dados) {
        Usuario administrador = acesso.administrador();
        Usuario atual = buscar(id);
        String email = normalizarEmail(dados.email());
        verificarEmail(email, id);
        if (atual.getPerfil() != dados.perfil()) {
            verificarUltimoAdministrador(atual);
            verificarVinculos(id);
        }
        String hash = dados.senha() == null ? atual.getSenhaHash() : codificar(dados.senha());
        usuarios.atualizar(id, dados.nome().strip(), email, hash, dados.perfil());
        auditoria.registrar(administrador, "USUARIO_ALTERADO id=" + id);
        return UsuarioDados.de(buscar(id));
    }

    @Transactional
    public void excluir(long id) {
        Usuario administrador = acesso.administrador();
        Usuario atual = buscar(id);
        verificarUltimoAdministrador(atual);
        verificarVinculos(id);
        usuarios.excluir(id);
        auditoria.registrar(administrador, "USUARIO_EXCLUIDO id=" + id);
    }

    @Transactional
    public void inicializarAdministrador(Cadastro dados) {
        String email = normalizarEmail(dados.email());
        var existente = usuarios.porEmail(email);
        if (existente.isPresent()) {
            if (existente.get().getPerfil() != Perfil.ADMINISTRADOR) {
                throw new IllegalStateException("O e-mail do administrador inicial já pertence a um vendedor.");
            }
            return;
        }

        long id = usuarios.inserir(dados.nome().strip(), email, codificar(dados.senha()), Perfil.ADMINISTRADOR);
        auditoria.registrar(0, "sistema", "ADMINISTRADOR_INICIAL_CADASTRADO id=" + id);
    }

    private Usuario buscar(long id) {
        return usuarios.buscar(id).orElseThrow(() -> ApiException.naoEncontrado("Usuário não encontrado."));
    }

    private void verificarEmail(String email, long id) {
        if (usuarios.porEmail(email).filter(usuario -> usuario.getId() != id).isPresent()) {
            throw ApiException.conflito("Já existe um usuário com este e-mail.");
        }
    }

    private void verificarUltimoAdministrador(Usuario usuario) {
        if (usuario.getPerfil() == Perfil.ADMINISTRADOR && usuarios.contarAdministradores() == 1) {
            throw ApiException.conflito("O sistema deve manter pelo menos um administrador.");
        }
    }

    private void verificarVinculos(long id) {
        if (oportunidades.temVendedor(id)) {
            throw ApiException.conflito("Transfira as oportunidades deste vendedor antes de alterar seu perfil ou excluí-lo.");
        }
    }

    private String codificar(String senha) {
        if (senha.isBlank() || !senhaCompativel(senha)) {
            throw ApiException.invalido("Use uma senha não vazia de até 72 bytes em UTF-8.");
        }
        return senhas.encode(senha);
    }

    static boolean senhaCompativel(String senha) {
        return senha.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    static String normalizarEmail(String email) {
        return email.toLowerCase(Locale.ROOT);
    }
}
