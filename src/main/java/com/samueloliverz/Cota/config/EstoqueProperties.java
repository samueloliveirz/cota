package com.samueloliverz.Cota.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@ConfigurationProperties(prefix = "estoque")
public record EstoqueProperties(
        String planilhaId,
        String credenciais
) {
    private static final Pattern LINK_PLANILHA = Pattern.compile("/spreadsheets/(?:u/\\d+/)?d/([A-Za-z0-9_-]+)");

    // Aceita o link inteiro da planilha ou só o ID
    public EstoqueProperties {
        if (planilhaId != null) {
            Matcher link = LINK_PLANILHA.matcher(planilhaId);
            planilhaId = link.find() ? link.group(1) : planilhaId.trim();
        }
    }

    public boolean configurado() {
        return planilhaId != null && !planilhaId.isBlank()
                && credenciais != null && !credenciais.isBlank();
    }
}
