package com.nexa.crm.repositories;

import com.nexa.crm.models.Cliente;
import com.nexa.crm.models.Cliente.Classificacao;
import java.text.Normalizer;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class ClienteRepository {
    private static final String SELECAO = """
        SELECT c.*, EXISTS (SELECT 1 FROM fotos f WHERE f.cliente_id = c.id) AS tem_foto FROM clientes c
        """;
    private static final Pattern ACENTOS = Pattern.compile("\\p{M}+");
    private static final RowMapper<Cliente> MAPEAR = (rs, row) ->
        new Cliente(rs.getLong("id"), rs.getString("nome"), rs.getString("email"), rs.getString("telefone"),
                    Classificacao.valueOf(rs.getString("classificacao")), rs.getBoolean("tem_foto"),
                    Instant.parse(rs.getString("criado_em")));

    private final JdbcClient jdbc;

    public ClienteRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<Cliente> listar(String busca) {
        return jdbc.sql(SELECAO + " WHERE instr(c.termos_busca, :busca) > 0 ORDER BY c.id")
            .param("busca", normalizar(busca)).query(MAPEAR).list();
    }

    public Optional<Cliente> buscar(long id) {
        return jdbc.sql(SELECAO + " WHERE c.id = :id").param("id", id).query(MAPEAR).optional();
    }

    public long inserir(Cliente cliente) {
        return preencher(jdbc.sql("""
                INSERT INTO clientes (nome, email, telefone, classificacao, termos_busca, criado_em)
                VALUES (:nome, :email, :telefone, :classificacao, :termos, :criadoEm) RETURNING id
                """), cliente).param("criadoEm", cliente.getCriadoEm().toString()).query(Long.class).single();
    }

    public void atualizar(Cliente cliente) {
        preencher(jdbc.sql("""
                UPDATE clientes SET nome = :nome, email = :email, telefone = :telefone,
                    classificacao = :classificacao, termos_busca = :termos WHERE id = :id
                """), cliente).param("id", cliente.getId()).update();
    }

    public long contar() {
        return jdbc.sql("SELECT count(*) FROM clientes").query(Long.class).single();
    }

    public void excluir(long id) {
        jdbc.sql("DELETE FROM clientes WHERE id = :id").param("id", id).update();
    }

    private JdbcClient.StatementSpec preencher(JdbcClient.StatementSpec sql, Cliente cliente) {
        String classificacao = cliente.getClassificacao().name();
        String termos = String.join("\n", cliente.getNome(), cliente.getEmail(), cliente.getTelefone(), classificacao);
        return sql.param("nome", cliente.getNome()).param("email", cliente.getEmail()).param("telefone", cliente.getTelefone())
            .param("classificacao", classificacao).param("termos", normalizar(termos));
    }

    private static String normalizar(String texto) {
        return ACENTOS.matcher(Normalizer.normalize(texto.strip(), Normalizer.Form.NFD)).replaceAll("")
            .toLowerCase(Locale.ROOT);
    }
}
