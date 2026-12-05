package com.nexa.crm.services;

import com.nexa.crm.exceptions.ApiException;
import com.nexa.crm.models.Arquivo.Conteudo;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.apache.pdfbox.Loader;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import org.w3c.dom.Element;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

@Component
public class ValidadorArquivo {
    private static final String DOCX = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
    private static final Map<String, String> TIPOS = Map.of(
        "jpg", "image/jpeg", "jpeg", "image/jpeg", "png", "image/png", "pdf", "application/pdf", "docx", DOCX);
    private static final Set<String> IMAGENS = Set.of("image/jpeg", "image/png");
    private static final long MB = 1024L * 1024L;
    private static final long MAX_PIXELS = 25_000_000L;
    private static final Set<String> PARTES_DOCX = Set.of("[Content_Types].xml", "_rels/.rels", "word/document.xml");
    private static final String TIPOS_NS = "http://schemas.openxmlformats.org/package/2006/content-types";
    private static final String RELACOES_NS = "http://schemas.openxmlformats.org/package/2006/relationships";

    public Conteudo validar(MultipartFile arquivo, boolean foto) {
        int limite = foto ? 5 : 10;
        if (arquivo.isEmpty()) {
            throw ApiException.invalido("Envie um arquivo com conteúdo.");
        }
        if (arquivo.getSize() > limite * MB) {
            throw ApiException.arquivoGrande("O arquivo deve ter até " + limite + " MB.");
        }
        String nome = normalizarNome(arquivo.getOriginalFilename());
        String extensao = nome.substring(nome.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        String tipo = TIPOS.get(extensao);
        if (!nome.contains(".") || tipo == null || (foto && !IMAGENS.contains(tipo))) {
            throw ApiException.arquivoInvalido(foto ? "Envie uma foto JPG ou PNG." : "Envie um arquivo PDF, DOCX, JPG ou PNG.");
        }

        try {
            byte[] bytes = arquivo.getBytes();
            boolean valido = switch (tipo) {
                case "image/jpeg", "image/png" -> validarImagem(bytes, tipo);
                case "application/pdf" -> validarPdf(bytes);
                case DOCX -> validarDocx(bytes);
                default -> false;
            };
            if (!valido) {
                throw ApiException.arquivoInvalido("O conteúdo do arquivo é inválido ou não corresponde à extensão.");
            }
            return new Conteudo(nome, tipo, bytes);
        } catch (IOException | SAXException | ParserConfigurationException erro) {
            throw ApiException.arquivoInvalido("O conteúdo do arquivo é inválido ou não pôde ser lido.");
        }
    }

    private String normalizarNome(String original) {
        if (original == null) {
            throw ApiException.invalido("Informe o nome do arquivo.");
        }
        String nome = original.replace('\\', '/');
        nome = nome.substring(nome.lastIndexOf('/') + 1)
            .replaceAll("[\\p{Cntrl}\\p{Cf}\\p{Zl}\\p{Zp}]", "_").strip();
        if (nome.isEmpty() || nome.length() > 180) {
            throw ApiException.invalido("Informe um nome de arquivo de até 180 caracteres.");
        }
        return nome;
    }

    private boolean validarImagem(byte[] bytes, String tipo) throws IOException {
        try (var entrada = new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
            Iterator<ImageReader> leitores = ImageIO.getImageReaders(entrada);
            if (!leitores.hasNext()) {
                return false;
            }
            ImageReader leitor = leitores.next();
            try {
                String formatoEsperado = tipo.equals("image/png") ? "PNG" : "JPEG";
                if (!formatoEsperado.equalsIgnoreCase(leitor.getFormatName())) {
                    return false;
                }
                leitor.setInput(entrada, true, true);
                long pixels = (long) leitor.getWidth(0) * leitor.getHeight(0);
                if (pixels <= 0 || pixels > MAX_PIXELS) {
                    return false;
                }
                boolean[] aviso = {false};
                leitor.addIIOReadWarningListener((origem, mensagem) -> aviso[0] = true);
                return leitor.read(0) != null && !aviso[0];
            } finally {
                leitor.dispose();
            }
        }
    }

    private boolean validarPdf(byte[] bytes) throws IOException {
        byte[] assinatura = "%PDF-".getBytes(StandardCharsets.US_ASCII);
        if (bytes.length <= assinatura.length || !Arrays.equals(bytes, 0, assinatura.length, assinatura, 0, assinatura.length)) {
            return false;
        }
        try (var documento = Loader.loadPDF(bytes)) {
            return !documento.isEncrypted() && documento.getNumberOfPages() > 0;
        }
    }

    private boolean validarDocx(byte[] bytes) throws IOException, SAXException, ParserConfigurationException {
        var encontradas = new java.util.HashMap<String, Element>();
        byte[] buffer = new byte[8192];
        long total = 0;
        int quantidade = 0;
        try (var zip = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            ZipEntry entrada;
            while ((entrada = zip.getNextEntry()) != null) {
                if (++quantidade > 1000) {
                    return false;
                }
                String nome = entrada.getName();
                boolean parteObrigatoria = PARTES_DOCX.contains(nome);
                var xml = parteObrigatoria ? new ByteArrayOutputStream() : null;
                int lidos;
                while ((lidos = zip.read(buffer)) != -1) {
                    total += lidos;
                    if (total > 50 * MB) {
                        return false;
                    }
                    if (parteObrigatoria) {
                        if (xml.size() + lidos > 10 * MB) {
                            return false;
                        }
                        xml.write(buffer, 0, lidos);
                    }
                }
                if (parteObrigatoria && encontradas.putIfAbsent(nome, lerXml(xml.toByteArray())) != null) {
                    return false;
                }
            }
        }
        if (encontradas.size() != PARTES_DOCX.size()) {
            return false;
        }
        Element tipos = encontradas.get("[Content_Types].xml");
        Element relacoes = encontradas.get("_rels/.rels");
        Element documento = encontradas.get("word/document.xml");
        return elemento(tipos, TIPOS_NS, "Types") && elemento(relacoes, RELACOES_NS, "Relationships")
            && documentoWord(documento) && temTipoDocumento(tipos) && temRelacaoDocumento(relacoes);
    }

    private boolean documentoWord(Element elemento) {
        return elemento(elemento, "http://schemas.openxmlformats.org/wordprocessingml/2006/main", "document")
            || elemento(elemento, "http://purl.oclc.org/ooxml/wordprocessingml/main", "document");
    }

    private boolean temTipoDocumento(Element tipos) {
        var entradas = tipos.getElementsByTagNameNS(TIPOS_NS, "Override");
        for (int i = 0; i < entradas.getLength(); i++) {
            Element entrada = (Element) entradas.item(i);
            if ("/word/document.xml".equals(entrada.getAttribute("PartName"))
                    && "application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"
                        .equals(entrada.getAttribute("ContentType"))) {
                return true;
            }
        }
        return false;
    }

    private boolean temRelacaoDocumento(Element relacoes) {
        var entradas = relacoes.getElementsByTagNameNS(RELACOES_NS, "Relationship");
        for (int i = 0; i < entradas.getLength(); i++) {
            Element entrada = (Element) entradas.item(i);
            String alvo = entrada.getAttribute("Target");
            if (("word/document.xml".equals(alvo) || "/word/document.xml".equals(alvo))
                    && entrada.getAttribute("Type").endsWith("/officeDocument")
                    && !"External".equals(entrada.getAttribute("TargetMode"))) {
                return true;
            }
        }
        return false;
    }

    private boolean elemento(Element elemento, String namespace, String nome) {
        return namespace.equals(elemento.getNamespaceURI()) && nome.equals(elemento.getLocalName());
    }

    private Element lerXml(byte[] xml) throws ParserConfigurationException, IOException, SAXException {
        var fabrica = DocumentBuilderFactory.newInstance();
        fabrica.setNamespaceAware(true);
        fabrica.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        fabrica.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        fabrica.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        fabrica.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        var leitor = fabrica.newDocumentBuilder();
        leitor.setErrorHandler(new DefaultHandler());
        return leitor.parse(new ByteArrayInputStream(xml)).getDocumentElement();
    }
}
