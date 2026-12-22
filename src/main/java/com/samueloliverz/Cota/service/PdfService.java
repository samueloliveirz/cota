package com.samueloliverz.Cota.service;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import com.samueloliverz.Cota.config.LojaProperties;
import com.samueloliverz.Cota.dto.OrcamentoResponse;
import com.samueloliverz.Cota.dto.OrdemManutencaoResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Base64;

@Service
@RequiredArgsConstructor
public class PdfService {

    // O Render roda em UTC; sem isso a hora no PDF sai 3h adiantada
    private static final ZoneId FUSO_LOJA = ZoneId.of("America/Sao_Paulo");

    private final TemplateEngine templateEngine;
    private final LojaProperties loja;

    private String logo;

    public byte[] gerarOrcamento(OrcamentoResponse orcamento) {
        Context context = new Context();
        context.setVariable("orcamento", orcamento);
        context.setVariable("loja", loja);

        return renderizar("pdf/orcamento-" + orcamento.tipo().name().toLowerCase(), context);
    }

    public byte[] gerarManutencao(OrdemManutencaoResponse ordem) {
        Context context = new Context();
        context.setVariable("ordem", ordem);
        context.setVariable("loja", loja);

        return renderizar("pdf/ordem-manutencao", context);
    }

    private byte[] renderizar(String template, Context context) {
        context.setVariable("logo", logo());
        context.setVariable("geradoEm", LocalDateTime.now(FUSO_LOJA));

        String html = templateEngine.process(template, context);

        try (ByteArrayOutputStream saida = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            builder.withHtmlContent(html, null);
            builder.toStream(saida);
            builder.run();
            return saida.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Erro ao gerar o PDF", e);
        }
    }

    // Sem URL base no PDF, a logo precisa ir embutida no HTML (data URI)
    private String logo() {
        if (logo != null || loja.logo() == null || loja.logo().isBlank()) {
            return logo;
        }
        ClassPathResource arquivo = new ClassPathResource(loja.logo());
        if (!arquivo.exists()) {
            return null;
        }
        String tipo = loja.logo().toLowerCase().endsWith(".png") ? "image/png" : "image/jpeg";
        try (InputStream entrada = arquivo.getInputStream()) {
            logo = "data:" + tipo + ";base64," + Base64.getEncoder().encodeToString(entrada.readAllBytes());
            return logo;
        } catch (IOException e) {
            throw new IllegalStateException("Erro ao ler a logo da loja", e);
        }
    }
}