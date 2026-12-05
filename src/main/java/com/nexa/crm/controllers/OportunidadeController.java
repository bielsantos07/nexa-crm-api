package com.nexa.crm.controllers;

import com.nexa.crm.dto.Api;
import com.nexa.crm.dto.Api.Resposta;
import com.nexa.crm.dto.OportunidadesDto.AlteracaoStatus;
import com.nexa.crm.dto.OportunidadesDto.Entrada;
import com.nexa.crm.dto.OportunidadesDto.OportunidadeDados;
import com.nexa.crm.models.StatusFunil;
import com.nexa.crm.services.OportunidadeService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/oportunidades")
public class OportunidadeController {
    private final OportunidadeService oportunidades;

    public OportunidadeController(OportunidadeService oportunidades) {
        this.oportunidades = oportunidades;
    }

    @GetMapping
    public Resposta<List<OportunidadeDados>> listar() {
        return Api.resposta(oportunidades.listar());
    }

    @GetMapping("/funil")
    public Resposta<Map<StatusFunil, List<OportunidadeDados>>> funil() {
        return Api.resposta(oportunidades.funil());
    }

    @PostMapping
    public ResponseEntity<Resposta<OportunidadeDados>> cadastrar(@Valid @RequestBody Entrada dados) {
        OportunidadeDados oportunidade = oportunidades.cadastrar(dados);
        return ResponseEntity.created(URI.create("/oportunidades/" + oportunidade.id())).body(Api.resposta(oportunidade));
    }

    @GetMapping("/{id}")
    public Resposta<OportunidadeDados> obter(@PathVariable long id) {
        return Api.resposta(oportunidades.obter(id));
    }

    @PutMapping("/{id}")
    public Resposta<OportunidadeDados> atualizar(@PathVariable long id, @Valid @RequestBody Entrada dados) {
        return Api.resposta(oportunidades.atualizar(id, dados));
    }

    @PatchMapping("/{id}/status")
    public Resposta<OportunidadeDados> atualizarStatus(@PathVariable long id, @Valid @RequestBody AlteracaoStatus dados) {
        return Api.resposta(oportunidades.atualizarStatus(id, dados.status()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable long id) {
        oportunidades.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
