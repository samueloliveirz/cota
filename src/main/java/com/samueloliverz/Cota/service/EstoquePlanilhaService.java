package com.samueloliverz.Cota.service;

import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.services.sheets.v4.Sheets;
import com.google.api.services.sheets.v4.SheetsScopes;
import com.google.api.services.sheets.v4.model.BatchUpdateValuesRequest;
import com.google.api.services.sheets.v4.model.ValueRange;
import com.google.auth.http.HttpCredentialsAdapter;
import com.google.auth.oauth2.GoogleCredentials;
import com.samueloliverz.Cota.config.EstoqueProperties;
import com.samueloliverz.Cota.model.ItemOrcamento;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class EstoquePlanilhaService {

    private static final String ABA_CADASTRO = "'CADASTRO ÚNICO'";
    private static final int PRIMEIRA_LINHA = 6;
    private static final int COLUNA_CODIGO = 0;
    private static final int COLUNA_VENDAS_COTA = 18;

    private final Sheets sheets;
    private final String planilhaId;

    public EstoquePlanilhaService(EstoqueProperties properties) throws GeneralSecurityException, IOException {
        this.planilhaId = properties.planilhaId();
        this.sheets = properties.configurado() ? criarCliente(properties.credenciais()) : null;

        if (sheets == null) {
            log.info("Baixa de estoque desativada | GOOGLE_CREDENTIALS vazio={} | PLANILHA_ESTOQUE_ID vazio={}",
                    vazio(properties.credenciais()), vazio(properties.planilhaId()));
        }
    }

    public boolean ativo() {
        return sheets != null;
    }

    /**
     * Soma a quantidade vendida de cada item na coluna "Vendas Cota" da aba do fornecedor.
     * Todas as células são gravadas numa única chamada: ou entra tudo, ou nada.
     *
     * @return códigos que não foram encontrados na planilha
     */
    public List<String> darBaixa(List<ItemOrcamento> itens) throws IOException {
        Map<String, Integer> vendidoPorCodigo = somarPorCodigo(itens);
        if (!ativo() || vendidoPorCodigo.isEmpty()) {
            return List.of();
        }

        Map<String, String> fornecedorPorCodigo = lerCadastro();
        List<String> naoEncontrados = new ArrayList<>();
        Map<String, Map<String, Integer>> vendidoPorAba = new LinkedHashMap<>();

        vendidoPorCodigo.forEach((codigo, quantidade) -> {
            String fornecedor = fornecedorPorCodigo.get(codigo);
            if (fornecedor == null) {
                naoEncontrados.add(codigo);
            } else {
                vendidoPorAba.computeIfAbsent(fornecedor, f -> new HashMap<>()).put(codigo, quantidade);
            }
        });

        List<ValueRange> escritas = new ArrayList<>();
        for (var entrada : vendidoPorAba.entrySet()) {
            escritas.addAll(montarEscritas(entrada.getKey(), entrada.getValue(), naoEncontrados));
        }

        if (!escritas.isEmpty()) {
            sheets.spreadsheets().values()
                    .batchUpdate(planilhaId, new BatchUpdateValuesRequest()
                            .setValueInputOption("RAW")
                            .setData(escritas))
                    .execute();
        }
        return naoEncontrados;
    }

    private List<ValueRange> montarEscritas(String fornecedor, Map<String, Integer> vendidoPorCodigo,
                                            List<String> naoEncontrados) throws IOException {
        String aba = "'" + fornecedor.replace("'", "''") + "'";
        List<List<Object>> linhas = ler(aba + "!A" + PRIMEIRA_LINHA + ":S");

        Map<String, Integer> pendentes = new HashMap<>(vendidoPorCodigo);
        List<ValueRange> escritas = new ArrayList<>();

        for (int i = 0; i < linhas.size(); i++) {
            List<Object> linha = linhas.get(i);
            if (linha.isEmpty()) continue;

            String codigo = normalizar(linha.get(COLUNA_CODIGO));
            Integer vendido = pendentes.remove(codigo);
            if (vendido == null) continue;

            int jaVendidoPeloCota = linha.size() > COLUNA_VENDAS_COTA ? numero(linha.get(COLUNA_VENDAS_COTA)) : 0;
            escritas.add(new ValueRange()
                    .setRange(aba + "!S" + (PRIMEIRA_LINHA + i))
                    .setValues(List.of(List.of(jaVendidoPeloCota + vendido))));
        }

        // Está no CADASTRO ÚNICO mas ainda não apareceu na aba do fornecedor
        naoEncontrados.addAll(pendentes.keySet());
        return escritas;
    }

    private Map<String, String> lerCadastro() throws IOException {
        Map<String, String> fornecedorPorCodigo = new HashMap<>();
        for (List<Object> linha : ler(ABA_CADASTRO + "!A" + PRIMEIRA_LINHA + ":B")) {
            if (linha.size() < 2) continue;
            fornecedorPorCodigo.put(normalizar(linha.get(1)), linha.get(0).toString().trim());
        }
        return fornecedorPorCodigo;
    }

    private List<List<Object>> ler(String range) throws IOException {
        List<List<Object>> valores = sheets.spreadsheets().values()
                .get(planilhaId, range)
                .setValueRenderOption("UNFORMATTED_VALUE")
                .execute()
                .getValues();
        return valores == null ? List.of() : valores;
    }

    private Map<String, Integer> somarPorCodigo(List<ItemOrcamento> itens) {
        Map<String, Integer> soma = new LinkedHashMap<>();
        for (ItemOrcamento item : itens) {
            if (item.getCodigo() == null || item.getCodigo().isBlank()) continue;
            soma.merge(normalizar(item.getCodigo()), item.getQuantidade(), Integer::sum);
        }
        return soma;
    }

    // Ignora só o símbolo de diâmetro (3 variantes que parecem iguais na tela), espaços e maiúsculas.
    static String normalizar(Object codigo) {
        return codigo.toString()
                .replace("Ø", "").replace("ø", "").replace("⌀", "")
                .trim()
                .toUpperCase();
    }

    private static boolean vazio(String valor) {
        return valor == null || valor.isBlank();
    }

    private static int numero(Object valor) {
        String texto = valor.toString().trim();
        return texto.isEmpty() ? 0 : new BigDecimal(texto).intValue();
    }

    // Aceita o conteúdo do JSON (Render) ou o caminho do arquivo .json (máquina local)
    private static Sheets criarCliente(String credenciaisOuCaminho) throws GeneralSecurityException, IOException {
        String valor = credenciaisOuCaminho.trim();
        InputStream json = valor.startsWith("{")
                ? new ByteArrayInputStream(valor.getBytes(StandardCharsets.UTF_8))
                : Files.newInputStream(Path.of(valor));

        GoogleCredentials credenciais;
        try (json) {
            credenciais = GoogleCredentials.fromStream(json)
                    .createScoped(List.of(SheetsScopes.SPREADSHEETS));
        }
        log.info("Baixa de estoque ativada");

        return new Sheets.Builder(
                GoogleNetHttpTransport.newTrustedTransport(),
                GsonFactory.getDefaultInstance(),
                new HttpCredentialsAdapter(credenciais))
                .setApplicationName("Cota")
                .build();
    }
}