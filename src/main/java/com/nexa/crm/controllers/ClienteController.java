package com.nexa.crm.controllers;

import com.nexa.crm.dto.Api;
import com.nexa.crm.dto.Api.Resposta;
import com.nexa.crm.dto.ClientesDto.ClienteDados;
import com.nexa.crm.dto.ClientesDto.Entrada;
import com.nexa.crm.services.ClienteService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/clientes")
public class ClienteController {
    private final ClienteService clientes;

    public ClienteController(ClienteService clientes) {
        this.clientes = clientes;
    }

    @GetMapping
    public Resposta<List<ClienteDados>> listar(@RequestParam(defaultValue = "") String busca) {
        return Api.resposta(clientes.listar(busca));
    }

    @PostMapping
    public ResponseEntity<Resposta<ClienteDados>> cadastrar(@Valid @RequestBody Entrada dados) {
        ClienteDados cliente = clientes.cadastrar(dados);
        return ResponseEntity.created(URI.create("/clientes/" + cliente.id())).body(Api.resposta(cliente));
    }

    @GetMapping("/{id}")
    public Resposta<ClienteDados> obter(@PathVariable long id) {
        return Api.resposta(clientes.obter(id));
    }

    @PutMapping("/{id}")
    public Resposta<ClienteDados> atualizar(@PathVariable long id, @Valid @RequestBody Entrada dados) {
        return Api.resposta(clientes.atualizar(id, dados));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable long id) {
        clientes.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
