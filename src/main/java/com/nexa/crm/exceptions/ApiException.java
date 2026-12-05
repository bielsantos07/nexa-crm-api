package com.nexa.crm.exceptions;

import org.springframework.http.HttpStatus;

public class ApiException extends RuntimeException {
    private final HttpStatus status;
    private final String codigo;

    private ApiException(HttpStatus status, String codigo, String mensagem) {
        super(mensagem);
        this.status = status;
        this.codigo = codigo;
    }

    public HttpStatus getStatus() { return status; }
    public String getCodigo() { return codigo; }

    public static ApiException invalido(String mensagem) {
        return new ApiException(HttpStatus.BAD_REQUEST, "DADOS_INVALIDOS", mensagem);
    }

    public static ApiException naoAutenticado(String mensagem) {
        return new ApiException(HttpStatus.UNAUTHORIZED, "NAO_AUTENTICADO", mensagem);
    }

    public static ApiException proibido(String mensagem) {
        return new ApiException(HttpStatus.FORBIDDEN, "ACESSO_NEGADO", mensagem);
    }

    public static ApiException naoEncontrado(String recurso) {
        return new ApiException(HttpStatus.NOT_FOUND, "NAO_ENCONTRADO", recurso);
    }

    public static ApiException conflito(String mensagem) {
        return new ApiException(HttpStatus.CONFLICT, "CONFLITO", mensagem);
    }

    public static ApiException arquivoGrande(String mensagem) {
        return new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "ARQUIVO_GRANDE", mensagem);
    }

    public static ApiException arquivoInvalido(String mensagem) {
        return new ApiException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "ARQUIVO_INVALIDO", mensagem);
    }
}
