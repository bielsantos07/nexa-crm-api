package com.nexa.crm.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class RetornosDto {
    private RetornosDto() {}

    public record Entrada(
        @NotNull @Positive Long oportunidadeId,
        @NotNull LocalDate data,
        @NotBlank @Size(max = 160) String acao
    ) {}

    public record Importacao(
        @NotNull @Positive Long usuarioId,
        @NotNull UUID id,
        @NotNull @Valid Entrada entrada,
        Instant concluidoEm
    ) {}
}
