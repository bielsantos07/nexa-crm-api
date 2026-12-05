package com.nexa.crm.repositories;

import com.nexa.crm.models.Administrador;
import com.nexa.crm.models.Perfil;
import com.nexa.crm.models.Usuario;
import com.nexa.crm.models.Vendedor;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class UsuarioRepository {
    private static final RowMapper<Usuario> MAPEAR = (rs, row) -> {
        long id = rs.getLong("id");
        String nome = rs.getString("nome");
        String email = rs.getString("email");
        String senhaHash = rs.getString("senha_hash");
        return switch (Perfil.valueOf(rs.getString("perfil"))) {
            case ADMINISTRADOR -> new Administrador(id, nome, email, senhaHash);
            case VENDEDOR -> new Vendedor(id, nome, email, senhaHash);
        };
    };

    private final JdbcClient jdbc;

    public UsuarioRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<Usuario> listar() {
        return jdbc.sql("SELECT * FROM usuarios ORDER BY id").query(MAPEAR).list();
    }

    public Optional<Usuario> buscar(long id) {
        return jdbc.sql("SELECT * FROM usuarios WHERE id = :id").param("id", id).query(MAPEAR).optional();
    }

    public Optional<Usuario> porEmail(String email) {
        return jdbc.sql("SELECT * FROM usuarios WHERE email = :email").param("email", email).query(MAPEAR).optional();
    }

    public long inserir(String nome, String email, String hash, Perfil perfil) {
        return jdbc.sql("""
                INSERT INTO usuarios (nome, email, senha_hash, perfil)
                VALUES (:nome, :email, :hash, :perfil) RETURNING id
                """).param("nome", nome).param("email", email).param("hash", hash)
            .param("perfil", perfil.name()).query(Long.class).single();
    }

    public void atualizar(long id, String nome, String email, String hash, Perfil perfil) {
        jdbc.sql("""
                UPDATE usuarios SET nome = :nome, email = :email, senha_hash = :hash, perfil = :perfil WHERE id = :id
                """).param("id", id).param("nome", nome).param("email", email).param("hash", hash)
            .param("perfil", perfil.name()).update();
    }

    public long contarAdministradores() {
        return jdbc.sql("SELECT count(*) FROM usuarios WHERE perfil = 'ADMINISTRADOR'").query(Long.class).single();
    }

    public void excluir(long id) {
        jdbc.sql("DELETE FROM usuarios WHERE id = :id").param("id", id).update();
    }
}
