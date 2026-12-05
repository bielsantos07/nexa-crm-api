package com.nexa.crm.models;

public abstract class Usuario {
    private final long id;
    private final String nome;
    private final String email;
    private final String senhaHash;

    protected Usuario(long id, String nome, String email, String senhaHash) {
        this.id = id;
        this.nome = nome;
        this.email = email;
        this.senhaHash = senhaHash;
    }

    public long getId() { return id; }
    public String getNome() { return nome; }
    public String getEmail() { return email; }
    public String getSenhaHash() { return senhaHash; }
    public abstract Perfil getPerfil();
}
