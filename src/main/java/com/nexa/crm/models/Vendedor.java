package com.nexa.crm.models;

public class Vendedor extends Usuario {
    public Vendedor(long id, String nome, String email, String senhaHash) {
        super(id, nome, email, senhaHash);
    }

    @Override
    public Perfil getPerfil() {
        return Perfil.VENDEDOR;
    }
}
