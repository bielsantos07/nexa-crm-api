package com.nexa.crm.dto;

import com.nexa.crm.models.Perfil;
import com.nexa.crm.models.Usuario;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class UsuariosDto {
    private UsuariosDto() {}

    public record Login(
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = 72) String senha
    ) {}

    public record Cadastro(
        @NotBlank @Size(max = 100) String nome,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(min = 8, max = 72) String senha,
        @NotNull Perfil perfil
    ) {}

    public record Edicao(
        @NotBlank @Size(max = 100) String nome,
        @NotBlank @Email @Size(max = 254) String email,
        @Size(min = 8, max = 72) String senha,
        @NotNull Perfil perfil
    ) {}

    public record UsuarioDados(long id, String nome, String email, Perfil perfil) {
        public static UsuarioDados de(Usuario usuario) {
            return new UsuarioDados(usuario.getId(), usuario.getNome(), usuario.getEmail(), usuario.getPerfil());
        }
    }
}
