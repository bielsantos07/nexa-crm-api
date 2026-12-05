package com.nexa.crm.models;

public enum StatusFunil {
    NOVO, EM_CONTATO, QUALIFICADO, PROPOSTA, NEGOCIACAO, GANHO, PERDIDO;

    public boolean encerrado() {
        return this == GANHO || this == PERDIDO;
    }
}
