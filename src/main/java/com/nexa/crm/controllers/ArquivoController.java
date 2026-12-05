package com.nexa.crm.controllers;

import com.nexa.crm.dto.Api;
import com.nexa.crm.dto.Api.Resposta;
import com.nexa.crm.dto.ArquivosDto.Anexo;
import com.nexa.crm.dto.ArquivosDto.Foto;
import com.nexa.crm.models.Arquivo.Conteudo;
import com.nexa.crm.services.ArquivoService;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class ArquivoController {
    private final ArquivoService arquivos;

    public ArquivoController(ArquivoService arquivos) {
        this.arquivos = arquivos;
    }

    @PostMapping(path = "/clientes/{id}/foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Resposta<Foto> salvarFoto(@PathVariable long id, @RequestParam MultipartFile arquivo) {
        return Api.resposta(arquivos.salvarFoto(id, arquivo));
    }

    @GetMapping("/clientes/{id}/foto")
    public ResponseEntity<byte[]> foto(@PathVariable long id) {
        return responder(arquivos.foto(id), ContentDisposition.inline().build());
    }

    @DeleteMapping("/clientes/{id}/foto")
    public ResponseEntity<Void> excluirFoto(@PathVariable long id) {
        arquivos.excluirFoto(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(path = "/clientes/{id}/anexos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Resposta<Anexo>> adicionarAnexo(@PathVariable long id, @RequestParam MultipartFile arquivo) {
        Anexo anexo = arquivos.adicionarAnexo(id, arquivo);
        return ResponseEntity.created(URI.create("/anexos/" + anexo.id() + "/download")).body(Api.resposta(anexo));
    }

    @GetMapping("/clientes/{id}/anexos")
    public Resposta<List<Anexo>> listarAnexos(@PathVariable long id) {
        return Api.resposta(arquivos.listarAnexos(id));
    }

    @GetMapping("/anexos/{id}/download")
    public ResponseEntity<byte[]> baixarAnexo(@PathVariable long id) {
        Conteudo anexo = arquivos.baixarAnexo(id);
        return responder(anexo, ContentDisposition.attachment().filename(anexo.nome(), StandardCharsets.UTF_8).build());
    }

    @DeleteMapping("/anexos/{id}")
    public ResponseEntity<Void> excluirAnexo(@PathVariable long id) {
        arquivos.excluirAnexo(id);
        return ResponseEntity.noContent().build();
    }

    private ResponseEntity<byte[]> responder(Conteudo arquivo, ContentDisposition disposicao) {
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(arquivo.tipo()))
            .contentLength(arquivo.bytes().length)
            .header(HttpHeaders.CONTENT_DISPOSITION, disposicao.toString())
            .body(arquivo.bytes());
    }
}
