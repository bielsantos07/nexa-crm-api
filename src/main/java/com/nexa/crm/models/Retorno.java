package com.nexa.crm.models;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record Retorno(UUID id, long oportunidadeId, LocalDate data, String acao, Instant concluidoEm) {}
