package com.nexa.crm.repositories;

import com.nexa.crm.models.Oportunidade;
import com.nexa.crm.models.StatusFunil;
import java.math.BigDecimal;
import java.sql.Types;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class OportunidadeRepository {
    public record Registro(Oportunidade oportunidade, String clienteNome, String vendedorNome) {}
    public record TotalEstagio(StatusFunil status, long quantidade, BigDecimal valor) {}

    private static final String SELECAO = """
        SELECT o.*, c.nome AS cliente_nome, u.nome AS vendedor_nome
        FROM oportunidades o JOIN clientes c ON o.cliente_id = c.id JOIN usuarios u ON o.vendedor_id = u.id
        """;
    private static final RowMapper<Registro> MAPEAR = (rs, row) ->
        new Registro(new Oportunidade(rs.getLong("id"), rs.getString("titulo"), rs.getString("descricao"),
                       rs.getLong("cliente_id"), rs.getLong("vendedor_id"),
                       BigDecimal.valueOf(rs.getLong("valor_centavos"), 2), StatusFunil.valueOf(rs.getString("status")),
                       LocalDate.parse(rs.getString("data_prevista")), Instant.parse(rs.getString("criado_em"))),
                     rs.getString("cliente_nome"), rs.getString("vendedor_nome"));

    private final JdbcClient jdbc;

    public OportunidadeRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<Registro> listar(Long vendedorId) {
        return jdbc.sql(SELECAO + " WHERE (:vendedor IS NULL OR o.vendedor_id = :vendedor) ORDER BY o.id")
            .param("vendedor", vendedorId, Types.BIGINT).query(MAPEAR).list();
    }

    public Optional<Registro> buscar(long id) {
        return jdbc.sql(SELECAO + " WHERE o.id = :id").param("id", id).query(MAPEAR).optional();
    }

    public long inserir(Oportunidade oportunidade) {
        return preencher(jdbc.sql("""
                INSERT INTO oportunidades (titulo, descricao, cliente_id, vendedor_id, valor_centavos,
                    status, data_prevista, criado_em)
                VALUES (:titulo, :descricao, :cliente, :vendedor, :valor, :status, :data, :criadoEm) RETURNING id
                """), oportunidade).param("status", oportunidade.getStatus().name())
            .param("criadoEm", oportunidade.getCriadoEm().toString()).query(Long.class).single();
    }

    public void atualizar(Oportunidade oportunidade) {
        preencher(jdbc.sql("""
                UPDATE oportunidades SET titulo = :titulo, descricao = :descricao, cliente_id = :cliente,
                    vendedor_id = :vendedor, valor_centavos = :valor, data_prevista = :data WHERE id = :id
                """), oportunidade).param("id", oportunidade.getId()).update();
    }

    public void atualizarStatus(long id, StatusFunil status) {
        jdbc.sql("UPDATE oportunidades SET status = :status WHERE id = :id")
            .param("id", id).param("status", status.name()).update();
    }

    public void excluir(long id) {
        jdbc.sql("DELETE FROM oportunidades WHERE id = :id").param("id", id).update();
    }

    public boolean temCliente(long clienteId) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM oportunidades WHERE cliente_id = :id)")
            .param("id", clienteId).query(Boolean.class).single();
    }

    public boolean temVendedor(long vendedorId) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM oportunidades WHERE vendedor_id = :id)")
            .param("id", vendedorId).query(Boolean.class).single();
    }

    public List<TotalEstagio> totais(Long vendedorId) {
        return jdbc.sql("""
                SELECT status, count(*) AS quantidade, sum(valor_centavos) AS valor FROM oportunidades
                WHERE (:vendedor IS NULL OR vendedor_id = :vendedor) GROUP BY status
                """).param("vendedor", vendedorId, Types.BIGINT)
            .query((rs, row) -> new TotalEstagio(StatusFunil.valueOf(rs.getString("status")),
                    rs.getLong("quantidade"), BigDecimal.valueOf(rs.getLong("valor"), 2))).list();
    }

    private JdbcClient.StatementSpec preencher(JdbcClient.StatementSpec sql, Oportunidade oportunidade) {
        return sql.param("titulo", oportunidade.getTitulo()).param("descricao", oportunidade.getDescricao())
            .param("cliente", oportunidade.getClienteId()).param("vendedor", oportunidade.getVendedorId())
            .param("valor", oportunidade.getValorEstimado().movePointRight(2).longValueExact())
            .param("data", oportunidade.getDataPrevista().toString());
    }
}
