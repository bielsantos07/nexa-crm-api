package com.nexa.crm.dto;

import com.nexa.crm.models.StatusFunil;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;

public final class OportunidadesDto {
    private OportunidadesDto() {}

    public record Entrada(
        @NotBlank @Size(max = 150) String titulo,
        @NotNull @Size(max = 4000) String descricao,
        @NotNull @Positive Long clienteId,
        @Positive Long vendedorId,
        @NotNull @PositiveOrZero @DecimalMax("100000000") @Digits(integer = 9, fraction = 2) BigDecimal valorEstimado,
        @NotNull LocalDate dataPrevista
    ) {}

    public record AlteracaoStatus(@NotNull StatusFunil status) {}

    public record Referencia(long id, String nome) {}

    public record OportunidadeDados(long id, String titulo, String descricao, Referencia cliente, Referencia vendedor,
                                    BigDecimal valorEstimado, StatusFunil status, LocalDate dataPrevista, Instant criadoEm) {}

    public record Dashboard(long totalClientes, long totalOportunidades, long oportunidadesAbertas,
                            long oportunidadesGanhas, long oportunidadesPerdidas, BigDecimal valorEmNegociacao,
                            BigDecimal valorGanho, Map<StatusFunil, Long> distribuicaoPorEstagio) {}
}
