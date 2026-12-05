package com.nexa.crm.models;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public class Oportunidade {
    private final long id;
    private final String titulo;
    private final String descricao;
    private final long clienteId;
    private final long vendedorId;
    private final BigDecimal valorEstimado;
    private StatusFunil status;
    private final LocalDate dataPrevista;
    private final Instant criadoEm;

    public Oportunidade(String titulo, String descricao, long clienteId, long vendedorId, BigDecimal valorEstimado,
                        LocalDate dataPrevista) {
        this(0, titulo, descricao, clienteId, vendedorId, valorEstimado, StatusFunil.NOVO, dataPrevista, Instant.now());
    }

    public Oportunidade(long id, String titulo, String descricao, long clienteId, long vendedorId,
                        BigDecimal valorEstimado, StatusFunil status, LocalDate dataPrevista, Instant criadoEm) {
        this.id = id;
        this.titulo = titulo;
        this.descricao = descricao;
        this.clienteId = clienteId;
        this.vendedorId = vendedorId;
        this.valorEstimado = valorEstimado;
        this.status = status;
        this.dataPrevista = dataPrevista;
        this.criadoEm = criadoEm;
    }

    public long getId() { return id; }
    public String getTitulo() { return titulo; }
    public String getDescricao() { return descricao; }
    public long getClienteId() { return clienteId; }
    public long getVendedorId() { return vendedorId; }
    public BigDecimal getValorEstimado() { return valorEstimado; }
    public StatusFunil getStatus() { return status; }
    public LocalDate getDataPrevista() { return dataPrevista; }
    public Instant getCriadoEm() { return criadoEm; }

    public void avancarStatus(StatusFunil novoStatus) {
        if (status.encerrado()) {
            throw new IllegalStateException("A oportunidade já foi encerrada em " + status + ".");
        }
        if (novoStatus == null) {
            throw new IllegalStateException("Informe o novo status da oportunidade.");
        }
        if (novoStatus != StatusFunil.PERDIDO) {
            if (novoStatus.ordinal() <= status.ordinal()) {
                throw new IllegalStateException("O status deve avançar e não pode retroceder.");
            }
            if (novoStatus.ordinal() != status.ordinal() + 1) {
                throw new IllegalStateException("Avance primeiro para " + StatusFunil.values()[status.ordinal() + 1] + ".");
            }
        }
        status = novoStatus;
    }
}
