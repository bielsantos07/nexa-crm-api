package com.nexa.crm.models;

import java.time.Instant;

public class Cliente {
    public enum Classificacao { FRIO, MORNO, QUENTE }

    private final long id;
    private final String nome;
    private final String email;
    private final String telefone;
    private final Classificacao classificacao;
    private final boolean temFoto;
    private final Instant criadoEm;

    public Cliente(long id, String nome, String email, String telefone, Classificacao classificacao,
                   boolean temFoto, Instant criadoEm) {
        this.id = id;
        this.nome = nome;
        this.email = email;
        this.telefone = telefone;
        this.classificacao = classificacao;
        this.temFoto = temFoto;
        this.criadoEm = criadoEm;
    }

    public long getId() { return id; }
    public String getNome() { return nome; }
    public String getEmail() { return email; }
    public String getTelefone() { return telefone; }
    public Classificacao getClassificacao() { return classificacao; }
    public boolean temFoto() { return temFoto; }
    public Instant getCriadoEm() { return criadoEm; }
}
