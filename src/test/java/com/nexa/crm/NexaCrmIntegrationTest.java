package com.nexa.crm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import javax.imageio.ImageIO;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
class NexaCrmIntegrationTest {
    private static final String EMAIL_ADMIN = "admin@example.test";
    private static final String SENHA = UUID.randomUUID().toString();
    private static final Path DADOS = prepararDiretorio();

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcClient jdbc;

    @DynamicPropertySource
    static void propriedades(DynamicPropertyRegistry registro) {
        registro.add("nexa.diretorio-dados", DADOS::toString);
        registro.add("nexa.admin.email", () -> EMAIL_ADMIN);
        registro.add("nexa.admin.senha", () -> SENHA);
    }

    @Test
    void autenticaPorSessaoComCsrfEGerenciaUsuarios() throws Exception {
        mvc.perform(get("/auth/me")).andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.codigo").value("NAO_AUTENTICADO"));
        mvc.perform(post("/auth/login").contentType("application/json").content("{}"))
            .andExpect(status().isForbidden()).andExpect(jsonPath("$.codigo").value("CSRF_INVALIDO"));
        mvc.perform(options("/auth/login").header("Origin", "http://localhost:5173")
                .header("Access-Control-Request-Method", "POST")
                .header("Access-Control-Request-Headers", "content-type,x-csrf-token"))
            .andExpect(status().isOk()).andExpect(header().string("Access-Control-Allow-Credentials", "true"))
            .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));

        String hash = jdbc.sql("SELECT senha_hash FROM usuarios WHERE email = :email")
            .param("email", EMAIL_ADMIN).query(String.class).single();
        assertThat(hash).startsWith("$2").doesNotContain(SENHA);
        assertThat(jdbc.sql("PRAGMA foreign_keys").query(Integer.class).single()).isEqualTo(1);

        SessaoTeste anonimo = obterToken(null);
        enviar(post("/auth/login"), anonimo, Map.of("email", EMAIL_ADMIN, "senha", UUID.randomUUID().toString()))
            .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.mensagem").value("E-mail ou senha inválidos."));

        SessaoTeste admin = login(EMAIL_ADMIN);
        long idAdmin = dados(mvc.perform(get("/auth/me").session(admin.sessao()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.dados.perfil").value("ADMINISTRADOR"))
            .andExpect(jsonPath("$.dados.senhaHash").doesNotExist()).andReturn()).path("id").asLong();

        String email = "vendas-usuarios@example.test";
        long vendedorId = vendedor(admin, email);
        enviar(post("/usuarios"), admin, Map.of("nome", "Duplicado", "email", email.toUpperCase(java.util.Locale.ROOT),
                "senha", SENHA, "perfil", "VENDEDOR")).andExpect(status().isConflict());
        mvc.perform(get("/usuarios/{id}", vendedorId).session(admin.sessao()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.dados.senha").doesNotExist());
        enviar(put("/usuarios/{id}", vendedorId), admin, Map.of("nome", "Vendas Atualizadas", "email", email,
                "perfil", "VENDEDOR")).andExpect(status().isOk())
            .andExpect(jsonPath("$.dados.nome").value("Vendas Atualizadas"));

        SessaoTeste vendedor = login(email);
        mvc.perform(get("/usuarios").session(vendedor.sessao())).andExpect(status().isForbidden());
        escrever(delete("/usuarios/{id}", idAdmin), admin).andExpect(status().isConflict());
        escrever(delete("/usuarios/{id}", vendedorId), admin).andExpect(status().isNoContent());
        mvc.perform(get("/auth/me").session(vendedor.sessao())).andExpect(status().isUnauthorized());
        escrever(post("/auth/logout"), admin).andExpect(status().isNoContent());
        assertThat(admin.sessao().isInvalid()).isTrue();
    }

    @Test
    void persisteClientesOportunidadesFunilEDashboardComEscopo() throws Exception {
        SessaoTeste admin = login(EMAIL_ADMIN);
        String email = "vendas-funil@example.test";
        long vendedorId = vendedor(admin, email);
        long outroVendedorId = vendedor(admin, "vendas-outro@example.test");
        SessaoTeste vendedor = login(email);
        enviar(post("/clientes"), admin, Map.of("nome", " ")).andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.campos.email").isString());

        long clienteId = cliente(vendedor, "Agência Cenário");
        mvc.perform(get("/clientes/invalido").session(admin.sessao())).andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.codigo").value("DADOS_INVALIDOS"));
        mvc.perform(get("/clientes").param("busca", "AGENCIA CENARIO").session(admin.sessao()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.dados[0].id").value((int) clienteId));
        enviar(put("/clientes/{id}", clienteId), vendedor, clienteJson("Agência Atualizada"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.dados.nome").value("Agência Atualizada"));
        escrever(delete("/clientes/{id}", clienteId), vendedor).andExpect(status().isForbidden());

        long alheia = dados(enviar(post("/oportunidades"), admin, oportunidadeJson(clienteId, outroVendedorId))
            .andExpect(status().isCreated()).andReturn()).path("id").asLong();
        long propria = dados(enviar(post("/oportunidades"), vendedor, oportunidadeJson(clienteId, null))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.dados.vendedor.id").value((int) vendedorId))
            .andReturn()).path("id").asLong();
        mvc.perform(get("/oportunidades/{id}", alheia).session(vendedor.sessao())).andExpect(status().isNotFound());
        escrever(delete("/oportunidades/{id}", alheia), vendedor).andExpect(status().isNotFound());
        escrever(delete("/clientes/{id}", clienteId), admin).andExpect(status().isConflict());
        escrever(delete("/usuarios/{id}", vendedorId), admin).andExpect(status().isConflict());
        enviar(put("/oportunidades/{id}", propria), vendedor, oportunidadeJson(clienteId, null))
            .andExpect(status().isOk()).andExpect(jsonPath("$.dados.status").value("NOVO"));

        mudarStatus(propria, "PROPOSTA", vendedor).andExpect(status().isConflict())
            .andExpect(jsonPath("$.mensagem").value("Avance primeiro para EM_CONTATO."));
        mudarStatus(propria, "EM_CONTATO", vendedor).andExpect(status().isOk());
        mudarStatus(propria, "NOVO", vendedor).andExpect(status().isConflict());
        for (String etapa : new String[] {"QUALIFICADO", "PROPOSTA", "NEGOCIACAO"}) {
            mudarStatus(propria, etapa, vendedor).andExpect(status().isOk());
        }

        mvc.perform(get("/oportunidades/funil").session(vendedor.sessao())).andExpect(status().isOk())
            .andExpect(jsonPath("$.dados.NOVO").isEmpty())
            .andExpect(jsonPath("$.dados.NEGOCIACAO[0].id").value((int) propria));
        mvc.perform(get("/dashboard").session(vendedor.sessao())).andExpect(status().isOk())
            .andExpect(jsonPath("$.dados.totalOportunidades").value(1))
            .andExpect(jsonPath("$.dados.valorEmNegociacao").value(150.25));

        mudarStatus(propria, "GANHO", vendedor).andExpect(status().isOk());
        mudarStatus(propria, "PERDIDO", vendedor).andExpect(status().isConflict());
        mudarStatus(alheia, "PERDIDO", admin).andExpect(status().isOk());

        mvc.perform(get("/dashboard").session(admin.sessao())).andExpect(status().isOk())
            .andExpect(jsonPath("$.dados.oportunidadesGanhas").value(1))
            .andExpect(jsonPath("$.dados.oportunidadesPerdidas").value(1))
            .andExpect(jsonPath("$.dados.distribuicaoPorEstagio.GANHO").value(1))
            .andExpect(jsonPath("$.dados.valorGanho").value(150.25));
        escrever(delete("/oportunidades/{id}", propria), vendedor).andExpect(status().isNoContent());
        escrever(delete("/oportunidades/{id}", alheia), admin).andExpect(status().isNoContent());
        escrever(delete("/clientes/{id}", clienteId), admin).andExpect(status().isNoContent());
    }

    @Test
    void validaPersisteERecuperaFotosEAnexosComAuditoria() throws Exception {
        SessaoTeste admin = login(EMAIL_ADMIN);
        long clienteId = cliente(admin, "Cliente de anexos");
        String foto = "/clientes/" + clienteId + "/foto";
        String anexos = "/clientes/" + clienteId + "/anexos";
        byte[] png = imagem("png");
        byte[] jpg = imagem("jpg");

        arquivo(foto, admin, "falso.png", "image/png", new byte[] {1, 2, 3}).andExpect(status().isUnsupportedMediaType());
        arquivo(foto, admin, "grande.png", "image/png", new byte[5 * 1024 * 1024 + 1])
            .andExpect(status().isPayloadTooLarge());
        arquivo(anexos, admin, "grande.pdf", "application/pdf", new byte[10 * 1024 * 1024 + 1])
            .andExpect(status().isPayloadTooLarge());

        arquivo(foto, admin, "logo.png", "image/png", png).andExpect(status().isOk());
        mvc.perform(get(foto).session(admin.sessao())).andExpect(status().isOk())
            .andExpect(content().contentType("image/png")).andExpect(content().bytes(png));
        arquivo(foto, admin, "foto.jpg", "image/jpeg", jpg).andExpect(status().isOk());
        mvc.perform(get(foto).session(admin.sessao())).andExpect(status().isOk()).andExpect(content().bytes(jpg));

        byte[] pdf = pdf();
        long idPdf = dados(arquivo(anexos, admin, "../proposta.pdf", "application/pdf", pdf)
            .andExpect(status().isCreated()).andExpect(jsonPath("$.dados.nome").value("proposta.pdf")).andReturn())
            .path("id").asLong();
        byte[] docx = docx();
        long idDocx = dados(arquivo(anexos, admin, "briefing.docx", "application/octet-stream", docx)
            .andExpect(status().isCreated()).andReturn()).path("id").asLong();
        arquivo(anexos, admin, "falso.docx", "application/octet-stream", png).andExpect(status().isUnsupportedMediaType());
        mvc.perform(get(anexos).session(admin.sessao())).andExpect(status().isOk())
            .andExpect(jsonPath("$.dados.length()").value(2));
        mvc.perform(get("/anexos/{id}/download", idPdf)).andExpect(status().isUnauthorized());
        mvc.perform(get("/anexos/{id}/download", idPdf).session(admin.sessao()))
            .andExpect(status().isOk()).andExpect(content().contentType("application/pdf"))
            .andExpect(header().exists("Content-Disposition")).andExpect(content().bytes(pdf));
        mvc.perform(get("/anexos/{id}/download", idDocx).session(admin.sessao()))
            .andExpect(status().isOk()).andExpect(content().bytes(docx));

        escrever(delete(foto), admin).andExpect(status().isNoContent());
        mvc.perform(get(foto).session(admin.sessao())).andExpect(status().isNotFound());
        escrever(delete("/anexos/{id}", idPdf), admin).andExpect(status().isNoContent());
        escrever(delete("/clientes/{id}", clienteId), admin).andExpect(status().isNoContent());
        mvc.perform(get("/anexos/{id}/download", idDocx).session(admin.sessao())).andExpect(status().isNotFound());

        assertThat(Files.readString(DADOS.resolve("log.txt")))
            .contains("LOGIN", "FOTO_ENVIADA cliente=" + clienteId, "FOTO_REMOVIDA cliente=" + clienteId,
                      "ANEXO_ENVIADO id=" + idPdf, "ANEXO_REMOVIDO id=" + idDocx, "CLIENTE_EXCLUIDO id=" + clienteId)
            .doesNotContain(SENHA);
    }

    @Test
    void persisteRetornosComEscopoPorContaEImportacaoIdempotente() throws Exception {
        SessaoTeste admin = login(EMAIL_ADMIN);
        String email = "agenda-vendedor@example.test";
        long vendedorId = vendedor(admin, email);
        String outroEmail = "agenda-outra-conta@example.test";
        vendedor(admin, outroEmail);
        SessaoTeste comercial = login(email);
        SessaoTeste outro = login(outroEmail);
        long clienteId = cliente(admin, "Cliente da agenda");
        long oportunidadeId = dados(enviar(post("/oportunidades"), comercial, oportunidadeJson(clienteId, null))
            .andExpect(status().isCreated()).andReturn()).path("id").asLong();
        var entrada = Map.of("oportunidadeId", oportunidadeId, "data", "2027-02-03", "acao", "Confirmar orçamento");

        mvc.perform(get("/retornos")).andExpect(status().isUnauthorized());
        enviar(post("/retornos"), outro, entrada).andExpect(status().isNotFound());
        enviar(post("/retornos"), comercial, Map.of("oportunidadeId", oportunidadeId))
            .andExpect(status().isBadRequest());
        String id = dados(enviar(post("/retornos"), comercial, entrada).andExpect(status().isCreated())
            .andReturn()).path("id").asText();
        assertThat(jdbc.sql("SELECT acao FROM retornos WHERE id = :id").param("id", id).query(String.class).single())
            .isEqualTo("Confirmar orçamento");

        for (SessaoTeste sessao : new SessaoTeste[] {admin, outro}) {
            mvc.perform(get("/retornos").session(sessao.sessao())).andExpect(status().isOk())
                .andExpect(jsonPath("$.dados").isEmpty());
            escrever(patch("/retornos/{id}/concluir", id), sessao).andExpect(status().isNotFound());
        }
        var editado = Map.of("oportunidadeId", oportunidadeId, "data", "2027-02-04", "acao", "Validar orçamento");
        enviar(put("/retornos/{id}", id), comercial, editado).andExpect(status().isOk())
            .andExpect(jsonPath("$.dados.acao").value("Validar orçamento"));
        String conclusao = dados(escrever(patch("/retornos/{id}/concluir", id), comercial).andExpect(status().isOk())
            .andReturn()).path("concluidoEm").asText();
        assertThat(conclusao).isNotBlank();
        escrever(patch("/retornos/{id}/concluir", id), comercial).andExpect(status().isOk())
            .andExpect(jsonPath("$.dados.concluidoEm").value(conclusao));
        enviar(put("/retornos/{id}", id), comercial, entrada).andExpect(status().isConflict());

        String idImportado = UUID.randomUUID().toString();
        var importacao = Map.of("id", idImportado, "usuarioId", vendedorId, "entrada", entrada,
            "concluidoEm", "2026-12-01T14:30:00Z");
        enviar(post("/retornos/importacao"), outro, importacao).andExpect(status().isForbidden());
        for (int tentativa = 0; tentativa < 2; tentativa++) {
            enviar(post("/retornos/importacao"), comercial, importacao).andExpect(status().isOk())
                .andExpect(jsonPath("$.dados.id").value(idImportado))
                .andExpect(jsonPath("$.dados.concluidoEm").value("2026-12-01T14:30:00Z"));
        }
        mvc.perform(get("/retornos").session(comercial.sessao())).andExpect(status().isOk())
            .andExpect(jsonPath("$.dados.length()").value(2));
        mudarStatus(oportunidadeId, "PERDIDO", comercial).andExpect(status().isOk());
        enviar(post("/retornos"), comercial, entrada).andExpect(status().isConflict());
        escrever(delete("/oportunidades/{id}", oportunidadeId), admin).andExpect(status().isNoContent());
        assertThat(jdbc.sql("SELECT count(*) FROM retornos WHERE oportunidade_id = :id")
            .param("id", oportunidadeId).query(Integer.class).single()).isZero();
    }

    private SessaoTeste login(String email) throws Exception {
        SessaoTeste anonimo = obterToken(null);
        String idAntes = anonimo.sessao().getId();
        enviar(post("/auth/login"), anonimo, Map.of("email", email, "senha", SENHA))
            .andExpect(status().isOk()).andExpect(jsonPath("$.dados.email").value(email));
        assertThat(anonimo.sessao().getId()).isNotEqualTo(idAntes);
        return obterToken(anonimo.sessao());
    }

    private SessaoTeste obterToken(MockHttpSession sessao) throws Exception {
        var request = get("/auth/csrf");
        if (sessao != null) {
            request.session(sessao);
        }
        MvcResult resultado = mvc.perform(request).andExpect(status().isOk()).andReturn();
        return new SessaoTeste((MockHttpSession) resultado.getRequest().getSession(false),
                               dados(resultado).path("token").asText());
    }

    private long vendedor(SessaoTeste admin, String email) throws Exception {
        return dados(enviar(post("/usuarios"), admin,
                Map.of("nome", "Equipe comercial", "email", email, "senha", SENHA, "perfil", "VENDEDOR"))
            .andExpect(status().isCreated()).andReturn()).path("id").asLong();
    }

    private long cliente(SessaoTeste sessao, String nome) throws Exception {
        return dados(enviar(post("/clientes"), sessao, clienteJson(nome))
            .andExpect(status().isCreated()).andReturn()).path("id").asLong();
    }

    private Map<String, String> clienteJson(String nome) {
        return Map.of("nome", nome, "email", "contato@example.test", "telefone", "11987654321", "classificacao", "QUENTE");
    }

    private Map<String, Object> oportunidadeJson(long cliente, Long vendedor) {
        var dados = new java.util.HashMap<String, Object>();
        dados.put("titulo", "Ação promocional");
        dados.put("descricao", "Proposta completa");
        dados.put("clienteId", cliente);
        dados.put("vendedorId", vendedor);
        dados.put("valorEstimado", 150.25);
        dados.put("dataPrevista", "2027-03-15");
        return dados;
    }

    private ResultActions mudarStatus(long id, String etapa, SessaoTeste sessao) throws Exception {
        return enviar(patch("/oportunidades/{id}/status", id), sessao, Map.of("status", etapa));
    }

    private ResultActions arquivo(String rota, SessaoTeste sessao, String nome, String tipo, byte[] bytes) throws Exception {
        return escrever(multipart(rota).file(new MockMultipartFile("arquivo", nome, tipo, bytes)), sessao);
    }

    private ResultActions enviar(MockHttpServletRequestBuilder request, SessaoTeste sessao, Object corpo) throws Exception {
        return escrever(request.contentType("application/json").content(json.writeValueAsBytes(corpo)), sessao);
    }

    private ResultActions escrever(MockHttpServletRequestBuilder request, SessaoTeste sessao) throws Exception {
        return mvc.perform(request.session(sessao.sessao()).header("X-CSRF-TOKEN", sessao.csrf()));
    }

    private JsonNode dados(MvcResult resultado) throws IOException {
        return json.readTree(resultado.getResponse().getContentAsByteArray()).path("dados");
    }

    private static Path prepararDiretorio() {
        try {
            return Files.createTempDirectory(Files.createDirectories(Path.of("target")), "dados-teste-");
        } catch (IOException erro) {
            throw new IllegalStateException(erro);
        }
    }

    private byte[] imagem(String tipo) throws IOException {
        var saida = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(3, 3, BufferedImage.TYPE_INT_RGB), tipo, saida);
        return saida.toByteArray();
    }

    private byte[] pdf() throws IOException {
        var saida = new ByteArrayOutputStream();
        try (var documento = new PDDocument()) {
            documento.addPage(new PDPage());
            documento.save(saida);
        }
        return saida.toByteArray();
    }

    private byte[] docx() throws IOException {
        var saida = new ByteArrayOutputStream();
        try (var zip = new ZipOutputStream(saida)) {
            entrada(zip, "[Content_Types].xml", """
                <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
                </Types>
                """);
            entrada(zip, "_rels/.rels", """
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
                </Relationships>
                """);
            entrada(zip, "word/document.xml", """
                <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body/></w:document>
                """);
        }
        return saida.toByteArray();
    }

    private void entrada(ZipOutputStream zip, String nome, String xml) throws IOException {
        zip.putNextEntry(new ZipEntry(nome));
        zip.write(xml.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    private record SessaoTeste(MockHttpSession sessao, String csrf) {}
}
