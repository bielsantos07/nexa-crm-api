package com.nexa.crm.models;

import java.time.Instant;

public final class Arquivo {
    private Arquivo() {}

    public record Conteudo(String nome, String tipo, byte[] bytes) {}
    public record Anexo(long id, long clienteId, String nome, String tipo, long tamanho, Instant criadoEm) {}
}
