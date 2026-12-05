package com.nexa.crm.services;

import com.nexa.crm.dto.ArquivosDto.Anexo;
import com.nexa.crm.dto.ArquivosDto.Foto;
import com.nexa.crm.exceptions.ApiException;
import com.nexa.crm.models.Arquivo.Conteudo;
import com.nexa.crm.models.Usuario;
import com.nexa.crm.repositories.ArquivoRepository;
import com.nexa.crm.repositories.ClienteRepository;
import com.nexa.crm.security.Acesso;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ArquivoService {
    private final ArquivoRepository arquivos;
    private final ClienteRepository clientes;
    private final ValidadorArquivo validador;
    private final Acesso acesso;
    private final Auditoria auditoria;

    public ArquivoService(ArquivoRepository arquivos, ClienteRepository clientes, ValidadorArquivo validador,
                          Acesso acesso, Auditoria auditoria) {
        this.arquivos = arquivos;
        this.clientes = clientes;
        this.validador = validador;
        this.acesso = acesso;
        this.auditoria = auditoria;
    }

    @Transactional
    public Foto salvarFoto(long clienteId, MultipartFile arquivo) {
        Usuario autor = acesso.usuarioAtual();
        verificarCliente(clienteId);
        arquivos.salvarFoto(clienteId, validador.validar(arquivo, true));
        auditoria.registrar(autor, "FOTO_ENVIADA cliente=" + clienteId);
        return new Foto("/clientes/" + clienteId + "/foto");
    }

    public Conteudo foto(long clienteId) {
        acesso.usuarioAtual();
        return arquivos.foto(clienteId).orElseThrow(() -> ApiException.naoEncontrado("Foto não encontrada."));
    }

    @Transactional
    public void excluirFoto(long clienteId) {
        Usuario autor = acesso.usuarioAtual();
        if (!arquivos.excluirFoto(clienteId)) {
            throw ApiException.naoEncontrado("Foto não encontrada.");
        }
        auditoria.registrar(autor, "FOTO_REMOVIDA cliente=" + clienteId);
    }

    @Transactional
    public Anexo adicionarAnexo(long clienteId, MultipartFile arquivo) {
        Usuario autor = acesso.usuarioAtual();
        verificarCliente(clienteId);
        Conteudo conteudo = validador.validar(arquivo, false);
        Instant criadoEm = Instant.now();
        long id = arquivos.inserirAnexo(clienteId, conteudo, criadoEm);
        auditoria.registrar(autor, "ANEXO_ENVIADO id=" + id + " cliente=" + clienteId);
        return new Anexo(id, clienteId, conteudo.nome(), conteudo.tipo(), conteudo.bytes().length, criadoEm);
    }

    @Transactional(readOnly = true)
    public List<Anexo> listarAnexos(long clienteId) {
        acesso.usuarioAtual();
        verificarCliente(clienteId);
        return arquivos.listarAnexos(clienteId).stream()
            .map(anexo -> new Anexo(anexo.id(), anexo.clienteId(), anexo.nome(), anexo.tipo(), anexo.tamanho(), anexo.criadoEm()))
            .toList();
    }

    public Conteudo baixarAnexo(long id) {
        acesso.usuarioAtual();
        return arquivos.conteudoAnexo(id).orElseThrow(() -> ApiException.naoEncontrado("Anexo não encontrado."));
    }

    @Transactional
    public void excluirAnexo(long id) {
        Usuario autor = acesso.usuarioAtual();
        var anexo = arquivos.anexo(id).orElseThrow(() -> ApiException.naoEncontrado("Anexo não encontrado."));
        arquivos.excluirAnexo(id);
        auditoria.registrar(autor, "ANEXO_REMOVIDO id=" + id + " cliente=" + anexo.clienteId());
    }

    private void verificarCliente(long id) {
        clientes.buscar(id).orElseThrow(() -> ApiException.naoEncontrado("Cliente não encontrado."));
    }
}
