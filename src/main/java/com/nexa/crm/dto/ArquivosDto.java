package com.nexa.crm.dto;

import java.time.Instant;

public final class ArquivosDto {
    private ArquivosDto() {}

    public record Foto(String foto) {}
    public record Anexo(long id, long clienteId, String nome, String tipo, long tamanho, Instant criadoEm) {}
}
