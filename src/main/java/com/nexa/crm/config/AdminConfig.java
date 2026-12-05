package com.nexa.crm.config;

import com.nexa.crm.dto.UsuariosDto.Cadastro;
import com.nexa.crm.models.Perfil;
import com.nexa.crm.services.UsuarioService;
import jakarta.validation.Validator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AdminConfig {
    @Bean
    ApplicationRunner administradorInicial(UsuarioService usuarios, Validator validator,
            @Value("${nexa.admin.nome}") String nome, @Value("${nexa.admin.email}") String email,
            @Value("${nexa.admin.senha}") String senha) {
        return args -> {
            if (email.isBlank() && senha.isEmpty()) {
                return;
            }
            var dados = new Cadastro(nome, email, senha, Perfil.ADMINISTRADOR);
            if (!validator.validate(dados).isEmpty()) {
                throw new IllegalStateException("Confira NEXA_ADMIN_NOME, NEXA_ADMIN_EMAIL e NEXA_ADMIN_SENHA.");
            }
            usuarios.inicializarAdministrador(dados);
        };
    }
}
