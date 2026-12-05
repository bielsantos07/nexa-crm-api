package com.nexa.crm.models;

public class Administrador extends Usuario {
    public Administrador(long id, String nome, String email, String senhaHash) {
        super(id, nome, email, senhaHash);
    }

    @Override
    public Perfil getPerfil() {
        return Perfil.ADMINISTRADOR;
    }
}
