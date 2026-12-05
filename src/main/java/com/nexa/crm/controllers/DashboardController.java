package com.nexa.crm.controllers;

import com.nexa.crm.dto.Api;
import com.nexa.crm.dto.Api.Resposta;
import com.nexa.crm.dto.OportunidadesDto.Dashboard;
import com.nexa.crm.services.OportunidadeService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DashboardController {
    private final OportunidadeService oportunidades;

    public DashboardController(OportunidadeService oportunidades) {
        this.oportunidades = oportunidades;
    }

    @GetMapping("/dashboard")
    public Resposta<Dashboard> consultar() {
        return Api.resposta(oportunidades.dashboard());
    }
}
