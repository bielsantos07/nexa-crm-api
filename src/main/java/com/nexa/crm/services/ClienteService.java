package com.nexa.crm.services;

import com.nexa.crm.dto.ClientesDto.ClienteDados;
import com.nexa.crm.dto.ClientesDto.Entrada;
import com.nexa.crm.exceptions.ApiException;
import com.nexa.crm.models.Cliente;
import com.nexa.crm.models.Usuario;
import com.nexa.crm.repositories.ArquivoRepository;
import com.nexa.crm.repositories.ClienteRepository;
import com.nexa.crm.repositories.OportunidadeRepository;
import com.nexa.crm.security.Acesso;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClienteService {
    private final ClienteRepository clientes;
    private final OportunidadeRepository oportunidades;
    private final ArquivoRepository arquivos;
    private final Acesso acesso;
    private final Auditoria auditoria;

    public ClienteService(ClienteRepository clientes, OportunidadeRepository oportunidades, ArquivoRepository arquivos,
                          Acesso acesso, Auditoria auditoria) {
        this.clientes = clientes;
        this.oportunidades = oportunidades;
        this.arquivos = arquivos;
        this.acesso = acesso;
        this.auditoria = auditoria;
    }

    public List<ClienteDados> listar(String busca) {
        acesso.usuarioAtual();
        return clientes.listar(busca).stream().map(ClienteDados::de).toList();
    }

    public ClienteDados obter(long id) {
        acesso.usuarioAtual();
        return ClienteDados.de(buscar(id));
    }

    @Transactional
    public ClienteDados cadastrar(Entrada dados) {
        Usuario autor = acesso.usuarioAtual();
        long id = clientes.inserir(converter(dados, 0, Instant.now()));
        auditoria.registrar(autor, "CLIENTE_CADASTRADO id=" + id);
        return ClienteDados.de(buscar(id));
    }

    @Transactional
    public ClienteDados atualizar(long id, Entrada dados) {
        Usuario autor = acesso.usuarioAtual();
        Cliente atual = buscar(id);
        clientes.atualizar(converter(dados, id, atual.getCriadoEm()));
        auditoria.registrar(autor, "CLIENTE_ALTERADO id=" + id);
        return ClienteDados.de(buscar(id));
    }

    @Transactional
    public void excluir(long id) {
        Usuario autor = acesso.administrador();
        Cliente cliente = buscar(id);
        if (oportunidades.temCliente(id)) {
            throw ApiException.conflito("Remova ou transfira as oportunidades vinculadas antes de excluir o cliente.");
        }
        var anexos = arquivos.listarAnexos(id);
        clientes.excluir(id);
        if (cliente.temFoto()) {
            auditoria.registrar(autor, "FOTO_REMOVIDA cliente=" + id);
        }
        anexos.forEach(anexo -> auditoria.registrar(autor, "ANEXO_REMOVIDO id=" + anexo.id() + " cliente=" + id));
        auditoria.registrar(autor, "CLIENTE_EXCLUIDO id=" + id);
    }

    private Cliente buscar(long id) {
        return clientes.buscar(id).orElseThrow(() -> ApiException.naoEncontrado("Cliente não encontrado."));
    }

    private Cliente converter(Entrada dados, long id, Instant criadoEm) {
        return new Cliente(id, dados.nome().strip(), dados.email(), dados.telefone(), dados.classificacao(), false, criadoEm);
    }
}
