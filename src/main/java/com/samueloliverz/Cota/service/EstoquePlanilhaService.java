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
import com.samueloliverz.Cota.dto.ProdutoPlanilhaResponse;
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
import java.time.Duration;
import java.time.Instant;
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
    private static final Duration VALIDADE_CADASTRO = Duration.ofMinutes(5);

    private final Sheets sheets;
    private final String planilhaId;

    private List<ProdutoPlanilhaResponse> cadastroEmCache = List.of();
    private Instant cadastroLidoEm = Instant.EPOCH;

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
        if (!ativo() || itens.stream().noneMatch(EstoquePlanilhaService::temCodigo)) {
            return List.of();
        }

        Map<String, String> fornecedorPorCodigo = lerCadastro();
        List<String> naoEncontrados = new ArrayList<>();
        Map<String, Map<String, Integer>> vendidoPorAba = new LinkedHashMap<>();

        for (ItemOrcamento item : itens) {
            if (!temCodigo(item)) continue;

            String codigo = acharCodigoNoTexto(item.getCodigo(), fornecedorPorCodigo);
            if (codigo == null) {
                naoEncontrados.add(item.getCodigo());
                continue;
            }
            vendidoPorAba.computeIfAbsent(fornecedorPorCodigo.get(codigo), f -> new HashMap<>())
                    .merge(codigo, item.getQuantidade(), Integer::sum);
        }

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

    /**
     * Sugestões pro autocomplete do campo Código. O cadastro fica guardado por alguns minutos
     * pra não chamar o Google a cada tecla digitada.
     */
    public synchronized List<ProdutoPlanilhaResponse> buscarProdutos(String termo) throws IOException {
        if (!ativo() || termo == null || termo.isBlank()) {
            return List.of();
        }
        if (Instant.now().isAfter(cadastroLidoEm.plus(VALIDADE_CADASTRO))) {
            cadastroEmCache = lerProdutos();
            cadastroLidoEm = Instant.now();
        }

        String busca = normalizar(termo);
        return cadastroEmCache.stream()
                .filter(produto -> normalizar(produto.rotulo()).contains(busca))
                .limit(10)
                .toList();
    }

    private List<ProdutoPlanilhaResponse> lerProdutos() throws IOException {
        List<ProdutoPlanilhaResponse> produtos = new ArrayList<>();
        for (List<Object> linha : ler(ABA_CADASTRO + "!A" + PRIMEIRA_LINHA + ":E")) {
            String codigo = celula(linha, 1);
            if (codigo.isEmpty()) continue;

            String descricao = (celula(linha, 2) + " " + celula(linha, 3)).trim();
            produtos.add(ProdutoPlanilhaResponse.de(celula(linha, 0), codigo, descricao, celula(linha, 4)));
        }
        return produtos;
    }

    // Sempre lido na hora (sem cache): a baixa não pode usar um cadastro desatualizado
    private Map<String, String> lerCadastro() throws IOException {
        Map<String, String> fornecedorPorCodigo = new HashMap<>();
        for (ProdutoPlanilhaResponse produto : lerProdutos()) {
            fornecedorPorCodigo.put(normalizar(produto.codigo()), produto.marca());
        }
        return fornecedorPorCodigo;
    }

    // O campo Código do orçamento vem como "Winters PFQ913ZRR1RR11 Manometro 60 bar":
    // procura, palavra por palavra, a primeira que é um código do cadastro.
    private static String acharCodigoNoTexto(String texto, Map<String, String> fornecedorPorCodigo) {
        for (String palavra : texto.trim().split("\\s+")) {
            String candidato = normalizar(palavra);
            if (fornecedorPorCodigo.containsKey(candidato)) {
                return candidato;
            }
        }
        return null;
    }

    private static boolean temCodigo(ItemOrcamento item) {
        return item.getCodigo() != null && !item.getCodigo().isBlank();
    }

    private static String celula(List<Object> linha, int coluna) {
        return linha.size() > coluna ? linha.get(coluna).toString().trim() : "";
    }

    private List<List<Object>> ler(String range) throws IOException {
        List<List<Object>> valores = sheets.spreadsheets().values()
                .get(planilhaId, range)
                .setValueRenderOption("UNFORMATTED_VALUE")
                .execute()
                .getValues();
        return valores == null ? List.of() : valores;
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