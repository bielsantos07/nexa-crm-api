package com.nexa.crm.services;

import com.nexa.crm.dto.OportunidadesDto.Dashboard;
import com.nexa.crm.dto.OportunidadesDto.Entrada;
import com.nexa.crm.dto.OportunidadesDto.OportunidadeDados;
import com.nexa.crm.dto.OportunidadesDto.Referencia;
import com.nexa.crm.exceptions.ApiException;
import com.nexa.crm.models.Oportunidade;
import com.nexa.crm.models.Perfil;
import com.nexa.crm.models.StatusFunil;
import com.nexa.crm.models.Usuario;
import com.nexa.crm.repositories.ClienteRepository;
import com.nexa.crm.repositories.OportunidadeRepository;
import com.nexa.crm.repositories.OportunidadeRepository.Registro;
import com.nexa.crm.repositories.UsuarioRepository;
import com.nexa.crm.security.Acesso;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OportunidadeService {
    private final OportunidadeRepository oportunidades;
    private final ClienteRepository clientes;
    private final UsuarioRepository usuarios;
    private final Acesso acesso;
    private final Auditoria auditoria;

    public OportunidadeService(OportunidadeRepository oportunidades, ClienteRepository clientes,
                               UsuarioRepository usuarios, Acesso acesso, Auditoria auditoria) {
        this.oportunidades = oportunidades;
        this.clientes = clientes;
        this.usuarios = usuarios;
        this.acesso = acesso;
        this.auditoria = auditoria;
    }

    public List<OportunidadeDados> listar() {
        return oportunidades.listar(escopo(acesso.usuarioAtual())).stream().map(this::converter).toList();
    }

    public Map<StatusFunil, List<OportunidadeDados>> funil() {
        Map<StatusFunil, List<OportunidadeDados>> funil = new EnumMap<>(StatusFunil.class);
        for (StatusFunil status : StatusFunil.values()) {
            funil.put(status, new ArrayList<>());
        }
        listar().forEach(oportunidade -> funil.get(oportunidade.status()).add(oportunidade));
        return funil;
    }

    public OportunidadeDados obter(long id) {
        return converter(buscarVisivel(id, acesso.usuarioAtual()));
    }

    @Transactional
    public OportunidadeDados cadastrar(Entrada dados) {
        Usuario autor = acesso.usuarioAtual();
        verificarCliente(dados.clienteId());
        long vendedorId = escolherVendedor(autor, dados.vendedorId(), null);
        var nova = new Oportunidade(dados.titulo().strip(), dados.descricao().strip(), dados.clienteId(), vendedorId,
                                    dados.valorEstimado(), dados.dataPrevista());
        long id = oportunidades.inserir(nova);
        auditoria.registrar(autor, "OPORTUNIDADE_CADASTRADA id=" + id);
        return converter(buscarVisivel(id, autor));
    }

    @Transactional
    public OportunidadeDados atualizar(long id, Entrada dados) {
        Usuario autor = acesso.usuarioAtual();
        Oportunidade atual = buscarVisivel(id, autor).oportunidade();
        verificarCliente(dados.clienteId());
        long vendedorId = escolherVendedor(autor, dados.vendedorId(), atual.getVendedorId());
        var editada = new Oportunidade(id, dados.titulo().strip(), dados.descricao().strip(), dados.clienteId(),
            vendedorId, dados.valorEstimado(), atual.getStatus(), dados.dataPrevista(), atual.getCriadoEm());
        oportunidades.atualizar(editada);
        auditoria.registrar(autor, "OPORTUNIDADE_ALTERADA id=" + id);
        return converter(buscarVisivel(id, autor));
    }

    @Transactional
    public OportunidadeDados atualizarStatus(long id, StatusFunil status) {
        Usuario autor = acesso.usuarioAtual();
        Registro registro = buscarVisivel(id, autor);
        Oportunidade oportunidade = registro.oportunidade();
        StatusFunil anterior = oportunidade.getStatus();
        try {
            oportunidade.avancarStatus(status);
        } catch (IllegalStateException erro) {
            throw ApiException.conflito(erro.getMessage());
        }
        oportunidades.atualizarStatus(id, oportunidade.getStatus());
        auditoria.registrar(autor, "OPORTUNIDADE_STATUS id=%d %s -> %s".formatted(id, anterior, status));
        return converter(registro);
    }

    @Transactional
    public void excluir(long id) {
        Usuario autor = acesso.usuarioAtual();
        buscarVisivel(id, autor);
        oportunidades.excluir(id);
        auditoria.registrar(autor, "OPORTUNIDADE_EXCLUIDA id=" + id);
    }

    @Transactional(readOnly = true)
    public Dashboard dashboard() {
        Usuario autor = acesso.usuarioAtual();
        Map<StatusFunil, Long> distribuicao = new EnumMap<>(StatusFunil.class);
        for (StatusFunil status : StatusFunil.values()) {
            distribuicao.put(status, 0L);
        }
        var valorNegociacao = BigDecimal.valueOf(0, 2);
        var valorGanho = BigDecimal.valueOf(0, 2);
        long total = 0;
        for (var estagio : oportunidades.totais(escopo(autor))) {
            distribuicao.put(estagio.status(), estagio.quantidade());
            total += estagio.quantidade();
            if (estagio.status() == StatusFunil.NEGOCIACAO) {
                valorNegociacao = estagio.valor();
            } else if (estagio.status() == StatusFunil.GANHO) {
                valorGanho = estagio.valor();
            }
        }
        long ganhas = distribuicao.get(StatusFunil.GANHO);
        long perdidas = distribuicao.get(StatusFunil.PERDIDO);
        return new Dashboard(clientes.contar(), total, total - ganhas - perdidas, ganhas, perdidas,
                             valorNegociacao, valorGanho, distribuicao);
    }

    private Registro buscarVisivel(long id, Usuario autor) {
        return oportunidades.buscar(id)
            .filter(registro -> autor.getPerfil() == Perfil.ADMINISTRADOR
                || registro.oportunidade().getVendedorId() == autor.getId())
            .orElseThrow(() -> ApiException.naoEncontrado("Oportunidade não encontrada."));
    }

    private Long escopo(Usuario usuario) {
        return usuario.getPerfil() == Perfil.ADMINISTRADOR ? null : usuario.getId();
    }

    private void verificarCliente(long id) {
        clientes.buscar(id).orElseThrow(() -> ApiException.naoEncontrado("Cliente não encontrado."));
    }

    private long escolherVendedor(Usuario autor, Long solicitado, Long anterior) {
        if (autor.getPerfil() == Perfil.VENDEDOR) {
            if (solicitado != null && solicitado != autor.getId()) {
                throw ApiException.proibido("Vendedores só podem atribuir oportunidades à própria conta.");
            }
            return autor.getId();
        }
        if (solicitado == null) {
            if (anterior != null) {
                return anterior;
            }
            throw ApiException.invalido("Informe o vendedorId para atribuir a oportunidade.");
        }
        if (usuarios.buscar(solicitado).filter(usuario -> usuario.getPerfil() == Perfil.VENDEDOR).isEmpty()) {
            throw ApiException.invalido("O vendedorId deve identificar um vendedor cadastrado.");
        }
        return solicitado;
    }

    private OportunidadeDados converter(Registro registro) {
        Oportunidade oportunidade = registro.oportunidade();
        return new OportunidadeDados(oportunidade.getId(), oportunidade.getTitulo(), oportunidade.getDescricao(),
            new Referencia(oportunidade.getClienteId(), registro.clienteNome()),
            new Referencia(oportunidade.getVendedorId(), registro.vendedorNome()), oportunidade.getValorEstimado(),
            oportunidade.getStatus(), oportunidade.getDataPrevista(), oportunidade.getCriadoEm());
    }
}
