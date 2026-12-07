package com.nexa.crm.controllers;

import com.nexa.crm.dto.Api;
import com.nexa.crm.dto.Api.Resposta;
import com.nexa.crm.dto.RetornosDto.Entrada;
import com.nexa.crm.dto.RetornosDto.Importacao;
import com.nexa.crm.models.Retorno;
import com.nexa.crm.services.RetornoService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/retornos")
public class RetornoController {
    private final RetornoService retornos;

    public RetornoController(RetornoService retornos) {
        this.retornos = retornos;
    }

    @GetMapping
    public Resposta<List<Retorno>> listar() {
        return Api.resposta(retornos.listar());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Resposta<Retorno> cadastrar(@Valid @RequestBody Entrada dados) {
        return Api.resposta(retornos.cadastrar(dados));
    }

    @PutMapping("/{id}")
    public Resposta<Retorno> atualizar(@PathVariable UUID id, @Valid @RequestBody Entrada dados) {
        return Api.resposta(retornos.atualizar(id, dados));
    }

    @PatchMapping("/{id}/concluir")
    public Resposta<Retorno> concluir(@PathVariable UUID id) {
        return Api.resposta(retornos.concluir(id));
    }

    @PostMapping("/importacao")
    public Resposta<Retorno> importar(@Valid @RequestBody Importacao dados) {
        return Api.resposta(retornos.importar(dados));
    }
}
