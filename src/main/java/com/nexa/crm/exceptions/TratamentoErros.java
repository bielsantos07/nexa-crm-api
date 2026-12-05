package com.nexa.crm.exceptions;

import com.nexa.crm.dto.Api.Erro;
import jakarta.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;

@RestControllerAdvice
public class TratamentoErros {
    private static final Logger LOG = LoggerFactory.getLogger(TratamentoErros.class);

    @ExceptionHandler(ApiException.class)
    ResponseEntity<Erro> regra(ApiException erro) {
        return ResponseEntity.status(erro.getStatus())
            .body(new Erro(erro.getCodigo(), erro.getMessage(), Map.of()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Erro> validacao(MethodArgumentNotValidException erro) {
        Map<String, String> campos = new LinkedHashMap<>();
        erro.getBindingResult().getFieldErrors().forEach(campo ->
            campos.putIfAbsent(campo.getField(), campo.getDefaultMessage()));
        return ResponseEntity.badRequest().body(new Erro("DADOS_INVALIDOS", "Revise os campos informados.", campos));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<Erro> jsonInvalido() {
        return regra(ApiException.invalido("Corpo JSON inválido. Confira os tipos, datas e valores aceitos."));
    }

    @ExceptionHandler(TypeMismatchException.class)
    ResponseEntity<Erro> parametroInvalido() {
        return regra(ApiException.invalido("Confira o tipo dos parâmetros na URL."));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ResponseEntity<Erro> tamanhoInvalido() {
        return regra(ApiException.arquivoGrande("O envio ultrapassa o limite de tamanho."));
    }

    @ExceptionHandler(MultipartException.class)
    ResponseEntity<Erro> multipartInvalido() {
        return regra(ApiException.invalido("Envie o arquivo em uma requisição multipart/form-data."));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<Erro> integridade() {
        return regra(ApiException.conflito("O registro entra em conflito com os dados existentes."));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Erro> restante(Exception erro, HttpServletRequest request) {
        if (erro instanceof ErrorResponse resposta && resposta.getStatusCode().is4xxClientError()) {
            return switch (resposta.getStatusCode().value()) {
                case 404 -> regra(ApiException.naoEncontrado("Rota não encontrada."));
                case 405 -> ResponseEntity.status(405).headers(resposta.getHeaders())
                    .body(new Erro("METODO_NAO_PERMITIDO", "Método HTTP não permitido para esta rota.", Map.of()));
                case 415 -> regra(ApiException.arquivoInvalido("Tipo de conteúdo não aceito para esta rota."));
                default -> regra(ApiException.invalido("Requisição inválida. Confira os parâmetros e o conteúdo."));
            };
        }
        LOG.error("Falha interna em requisição {}", request.getMethod(), erro);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(new Erro("ERRO_INTERNO", "Não foi possível concluir a operação.", Map.of()));
    }
}
