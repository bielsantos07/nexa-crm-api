package com.nexa.crm.services;

import com.nexa.crm.models.Usuario;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.OffsetDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
public class Auditoria {
    private static final Logger LOG = LoggerFactory.getLogger(Auditoria.class);
    private final ApplicationEventPublisher eventos;
    private final Path arquivo;

    public Auditoria(ApplicationEventPublisher eventos, Path diretorioDados) {
        this.eventos = eventos;
        this.arquivo = diretorioDados.resolve("log.txt");
    }

    public void registrar(Usuario usuario, String acao) {
        registrar(usuario.getId(), usuario.getEmail(), acao);
    }

    public void registrar(long usuarioId, String email, String acao) {
        eventos.publishEvent(new Atividade(OffsetDateTime.now(), usuarioId, email, acao));
    }

    @TransactionalEventListener(fallbackExecution = true)
    synchronized void gravar(Atividade evento) {
        String email = evento.email().replaceAll("[\\p{Cntrl}\\p{Zl}\\p{Zp}|]", "_");
        String linha = "%s | usuario=%d <%s> | %s%n"
            .formatted(evento.quando(), evento.usuarioId(), email, evento.acao());
        try {
            Files.writeString(arquivo, linha, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException erro) {
            LOG.error("Não foi possível gravar a auditoria em log.txt.", erro);
        }
    }

    record Atividade(OffsetDateTime quando, long usuarioId, String email, String acao) {}
}
