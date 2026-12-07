package com.nexa.crm.services;

import com.nexa.crm.dto.RetornosDto.Entrada;
import com.nexa.crm.dto.RetornosDto.Importacao;
import com.nexa.crm.exceptions.ApiException;
import com.nexa.crm.models.Perfil;
import com.nexa.crm.models.Retorno;
import com.nexa.crm.models.Usuario;
import com.nexa.crm.repositories.RetornoRepository;
import com.nexa.crm.security.Acesso;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RetornoService {
    private final RetornoRepository retornos;
    private final OportunidadeService oportunidades;
    private final Acesso acesso;
    private final Auditoria auditoria;

    public RetornoService(RetornoRepository retornos, OportunidadeService oportunidades, Acesso acesso, Auditoria auditoria) {
        this.retornos = retornos;
        this.oportunidades = oportunidades;
        this.acesso = acesso;
        this.auditoria = auditoria;
    }

    @Transactional(readOnly = true)
    public List<Retorno> listar() {
        Usuario autor = acesso.usuarioAtual();
        return retornos.listar(autor.getId(), autor.getPerfil() == Perfil.ADMINISTRADOR);
    }

    @Transactional
    public Retorno cadastrar(Entrada dados) {
        Usuario autor = acesso.usuarioAtual();
        verificarOportunidadeAberta(dados.oportunidadeId());
        Retorno retorno = montar(UUID.randomUUID(), dados, null);
        if (!retornos.inserir(autor.getId(), retorno)) {
            throw ApiException.conflito("Não foi possível criar o retorno. Tente novamente.");
        }
        auditoria.registrar(autor, "RETORNO_AGENDADO id=" + retorno.id());
        return retorno;
    }

    @Transactional
    public Retorno atualizar(UUID id, Entrada dados) {
        Usuario autor = acesso.usuarioAtual();
        Retorno atual = buscar(autor, id);
        if (atual.concluidoEm() != null) {
            throw ApiException.conflito("Este retorno já foi concluído.");
        }
        verificarOportunidadeAberta(atual.oportunidadeId());
        if (dados.oportunidadeId() != atual.oportunidadeId()) {
            verificarOportunidadeAberta(dados.oportunidadeId());
        }

        Retorno editado = montar(id, dados, null);
        retornos.atualizar(autor.getId(), editado);
        auditoria.registrar(autor, "RETORNO_ALTERADO id=" + id);
        return editado;
    }

    @Transactional
    public Retorno concluir(UUID id) {
        Usuario autor = acesso.usuarioAtual();
        Retorno atual = buscar(autor, id);
        oportunidades.obter(atual.oportunidadeId());
        if (atual.concluidoEm() != null) {
            return atual;
        }
        Instant quando = Instant.now();
        retornos.concluir(autor.getId(), id, quando);
        auditoria.registrar(autor, "RETORNO_CONCLUIDO id=" + id);
        return new Retorno(id, atual.oportunidadeId(), atual.data(), atual.acao(), quando);
    }

    @Transactional
    public Retorno importar(Importacao dados) {
        Usuario autor = acesso.usuarioAtual();
        if (autor.getId() != dados.usuarioId()) {
            throw ApiException.proibido("Entre na conta original para importar estes retornos.");
        }
        var existente = retornos.buscar(autor.getId(), dados.id());
        if (existente.isPresent()) {
            Retorno retorno = existente.get();
            oportunidades.obter(retorno.oportunidadeId());
            return retorno;
        }

        oportunidades.obter(dados.entrada().oportunidadeId());
        Retorno retorno = montar(dados.id(), dados.entrada(), dados.concluidoEm());
        if (retornos.inserir(autor.getId(), retorno)) {
            auditoria.registrar(autor, "RETORNO_IMPORTADO id=" + retorno.id());
            return retorno;
        }
        return buscar(autor, dados.id());
    }

    private Retorno buscar(Usuario autor, UUID id) {
        return retornos.buscar(autor.getId(), id)
            .orElseThrow(() -> ApiException.naoEncontrado("Retorno não encontrado."));
    }

    private void verificarOportunidadeAberta(long id) {
        if (oportunidades.obter(id).status().encerrado()) {
            throw ApiException.conflito("Selecione uma oportunidade aberta para agendar ou editar o retorno.");
        }
    }

    private Retorno montar(UUID id, Entrada dados, Instant conclusao) {
        return new Retorno(id, dados.oportunidadeId(), dados.data(), dados.acao().strip(), conclusao);
    }
}
