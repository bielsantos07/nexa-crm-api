package com.nexa.crm.controllers;

import com.nexa.crm.dto.Api;
import com.nexa.crm.dto.Api.Resposta;
import com.nexa.crm.dto.UsuariosDto.Cadastro;
import com.nexa.crm.dto.UsuariosDto.Edicao;
import com.nexa.crm.dto.UsuariosDto.UsuarioDados;
import com.nexa.crm.services.UsuarioService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/usuarios")
public class UsuarioController {
    private final UsuarioService usuarios;

    public UsuarioController(UsuarioService usuarios) {
        this.usuarios = usuarios;
    }

    @GetMapping
    public Resposta<List<UsuarioDados>> listar() {
        return Api.resposta(usuarios.listar());
    }

    @PostMapping
    public ResponseEntity<Resposta<UsuarioDados>> cadastrar(@Valid @RequestBody Cadastro dados) {
        UsuarioDados usuario = usuarios.cadastrar(dados);
        return ResponseEntity.created(URI.create("/usuarios/" + usuario.id())).body(Api.resposta(usuario));
    }

    @GetMapping("/{id}")
    public Resposta<UsuarioDados> obter(@PathVariable long id) {
        return Api.resposta(usuarios.obter(id));
    }

    @PutMapping("/{id}")
    public Resposta<UsuarioDados> atualizar(@PathVariable long id, @Valid @RequestBody Edicao dados) {
        return Api.resposta(usuarios.atualizar(id, dados));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable long id) {
        usuarios.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
