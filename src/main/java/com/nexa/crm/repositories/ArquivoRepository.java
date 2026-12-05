package com.nexa.crm.repositories;

import com.nexa.crm.models.Arquivo.Anexo;
import com.nexa.crm.models.Arquivo.Conteudo;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class ArquivoRepository {
    private static final RowMapper<Anexo> MAPEAR_ANEXO = (rs, row) ->
        new Anexo(rs.getLong("id"), rs.getLong("cliente_id"), rs.getString("nome"), rs.getString("tipo"),
                  rs.getLong("tamanho"), Instant.parse(rs.getString("criado_em")));
    private static final String ANEXOS = "SELECT id, cliente_id, nome, tipo, tamanho, criado_em FROM anexos";

    private final JdbcClient jdbc;

    public ArquivoRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void salvarFoto(long clienteId, Conteudo arquivo) {
        jdbc.sql("""
                INSERT INTO fotos (cliente_id, tipo, conteudo) VALUES (:id, :tipo, :conteudo)
                ON CONFLICT(cliente_id) DO UPDATE SET tipo = excluded.tipo, conteudo = excluded.conteudo
                """).param("id", clienteId).param("tipo", arquivo.tipo()).param("conteudo", arquivo.bytes()).update();
    }

    public Optional<Conteudo> foto(long clienteId) {
        return jdbc.sql("SELECT tipo, conteudo FROM fotos WHERE cliente_id = :id").param("id", clienteId)
            .query((rs, row) -> new Conteudo(null, rs.getString("tipo"), rs.getBytes("conteudo"))).optional();
    }

    public boolean excluirFoto(long clienteId) {
        return jdbc.sql("DELETE FROM fotos WHERE cliente_id = :id").param("id", clienteId).update() == 1;
    }

    public long inserirAnexo(long clienteId, Conteudo arquivo, Instant criadoEm) {
        return jdbc.sql("""
                INSERT INTO anexos (cliente_id, nome, tipo, tamanho, criado_em, conteudo)
                VALUES (:cliente, :nome, :tipo, :tamanho, :criadoEm, :conteudo) RETURNING id
                """).param("cliente", clienteId).param("nome", arquivo.nome()).param("tipo", arquivo.tipo())
            .param("tamanho", arquivo.bytes().length).param("criadoEm", criadoEm.toString())
            .param("conteudo", arquivo.bytes()).query(Long.class).single();
    }

    public List<Anexo> listarAnexos(long clienteId) {
        return jdbc.sql(ANEXOS + " WHERE cliente_id = :id ORDER BY id").param("id", clienteId).query(MAPEAR_ANEXO).list();
    }

    public Optional<Anexo> anexo(long id) {
        return jdbc.sql(ANEXOS + " WHERE id = :id").param("id", id).query(MAPEAR_ANEXO).optional();
    }

    public Optional<Conteudo> conteudoAnexo(long id) {
        return jdbc.sql("SELECT nome, tipo, conteudo FROM anexos WHERE id = :id").param("id", id)
            .query((rs, row) -> new Conteudo(rs.getString("nome"), rs.getString("tipo"), rs.getBytes("conteudo"))).optional();
    }

    public void excluirAnexo(long id) {
        jdbc.sql("DELETE FROM anexos WHERE id = :id").param("id", id).update();
    }
}
