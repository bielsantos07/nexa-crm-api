package com.nexa.crm.security;

import java.security.Principal;

public record Sessao(long id, String email) implements Principal {
    @Override
    public String getName() {
        return email;
    }
}
