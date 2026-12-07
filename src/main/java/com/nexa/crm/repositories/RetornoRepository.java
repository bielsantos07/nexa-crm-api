package com.nexa.crm.repositories;

import com.nexa.crm.models.Retorno;
import java.sql.Types;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class RetornoRepository {
    private static final RowMapper<Retorno> MAPEAR = (rs, row) -> {
        String concluidoEm = rs.getString("concluido_em");
        return new Retorno(UUID.fromString(rs.getString("id")), rs.getLong("oportunidade_id"),
            LocalDate.parse(rs.getString("data")), rs.getString("acao"),
            concluidoEm == null ? null : Instant.parse(concluidoEm));
    };

    private final JdbcClient jdbc;

    public RetornoRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<Retorno> listar(long usuarioId, boolean administrador) {
        return jdbc.sql("""
                SELECT r.* FROM retornos r JOIN oportunidades o ON o.id = r.oportunidade_id
                WHERE r.usuario_id = :usuario AND (:admin OR o.vendedor_id = :usuario)
                ORDER BY r.data, r.id
                """).param("usuario", usuarioId).param("admin", administrador).query(MAPEAR).list();
    }

    public Optional<Retorno> buscar(long usuarioId, UUID id) {
        return jdbc.sql("SELECT * FROM retornos WHERE usuario_id = :usuario AND id = :id")
            .param("usuario", usuarioId).param("id", id.toString()).query(MAPEAR).optional();
    }

    public boolean inserir(long usuarioId, Retorno retorno) {
        String conclusao = retorno.concluidoEm() == null ? null : retorno.concluidoEm().toString();
        return jdbc.sql("""
                INSERT INTO retornos (usuario_id, id, oportunidade_id, data, acao, concluido_em)
                VALUES (:usuario, :id, :oportunidade, :data, :acao, :conclusao)
                ON CONFLICT(usuario_id, id) DO NOTHING
                """).param("usuario", usuarioId).param("id", retorno.id().toString())
            .param("oportunidade", retorno.oportunidadeId()).param("data", retorno.data().toString())
            .param("acao", retorno.acao()).param("conclusao", conclusao, Types.VARCHAR).update() == 1;
    }

    public void atualizar(long usuarioId, Retorno retorno) {
        jdbc.sql("""
                UPDATE retornos SET oportunidade_id = :oportunidade, data = :data, acao = :acao
                WHERE usuario_id = :usuario AND id = :id
                """).param("usuario", usuarioId).param("id", retorno.id().toString())
            .param("oportunidade", retorno.oportunidadeId()).param("data", retorno.data().toString())
            .param("acao", retorno.acao()).update();
    }

    public void concluir(long usuarioId, UUID id, Instant quando) {
        jdbc.sql("UPDATE retornos SET concluido_em = :quando WHERE usuario_id = :usuario AND id = :id")
            .param("usuario", usuarioId).param("id", id.toString()).param("quando", quando.toString()).update();
    }
}
