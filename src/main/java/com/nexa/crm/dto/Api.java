package com.nexa.crm.dto;

import java.util.Map;

public final class Api {
    private Api() {}

    public record Resposta<T>(T dados) {}
    public record Erro(String codigo, String mensagem, Map<String, String> campos) {}

    public static <T> Resposta<T> resposta(T dados) {
        return new Resposta<>(dados);
    }
}
