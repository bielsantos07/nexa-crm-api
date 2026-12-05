package com.nexa.crm.dto;

import com.nexa.crm.models.Cliente;
import com.nexa.crm.models.Cliente.Classificacao;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class ClientesDto {
    private ClientesDto() {}

    public record Entrada(
        @NotBlank @Size(max = 100) String nome,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Pattern(regexp = "[0-9]{8,15}", message = "Informe de 8 a 15 dígitos.") String telefone,
        @NotNull Classificacao classificacao
    ) {}

    public record ClienteDados(long id, String nome, String email, String telefone,
                               Classificacao classificacao, String foto, Instant criadoEm) {
        public static ClienteDados de(Cliente cliente) {
            String foto = cliente.temFoto() ? "/clientes/" + cliente.getId() + "/foto" : null;
            return new ClienteDados(cliente.getId(), cliente.getNome(), cliente.getEmail(), cliente.getTelefone(),
                                    cliente.getClassificacao(), foto, cliente.getCriadoEm());
        }
    }
}
