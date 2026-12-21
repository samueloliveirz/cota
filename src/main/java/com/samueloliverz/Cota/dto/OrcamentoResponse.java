package com.samueloliverz.Cota.dto;

import com.samueloliverz.Cota.enums.FormaPagamento;
import com.samueloliverz.Cota.enums.Setor;
import com.samueloliverz.Cota.enums.StatusOrcamento;
import com.samueloliverz.Cota.enums.TipoOrcamento;
import com.samueloliverz.Cota.enums.TipoRetirada;
import com.samueloliverz.Cota.model.Orcamento;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record OrcamentoResponse(
        Long id,
        TipoOrcamento tipo,
        Setor setor,
        String vendedor,
        String empresa,
        String cnpj,
        String comprador,
        String telefone,
        String email,
        TipoRetirada tipoRetirada,
        String enderecoEnvio,
        FormaPagamento formaPagamento,
        String diasFaturamento,
        String observacao,
        String observacaoInterna,
        StatusOrcamento status,
        LocalDateTime dataCriacao,
        LocalDate dataValidade,
        List<ItemResponse> itens,
        BigDecimal subtotal,
        BigDecimal desconto,
        BigDecimal frete,
        BigDecimal valorSt,
        BigDecimal total
) {
    public static OrcamentoResponse from(Orcamento orcamento) {
        return new OrcamentoResponse(
                orcamento.getId(),
                orcamento.getTipo(),
                orcamento.getSetor(),
                orcamento.getVendedor(),
                orcamento.getEmpresa(),
                orcamento.getCnpj(),
                orcamento.getComprador(),
                orcamento.getTelefone(),
                orcamento.getEmail(),
                orcamento.getTipoRetirada(),
                orcamento.getEnderecoEnvio(),
                orcamento.getFormaPagamento(),
                orcamento.getDiasFaturamento(),
                orcamento.getObservacao(),
                orcamento.getObservacaoInterna(),
                orcamento.getStatus(),
                orcamento.getDataCriacao(),
                orcamento.getDataValidade(),
                orcamento.getItens().stream().map(ItemResponse::from).toList(),
                orcamento.calcularSubtotal(),
                orcamento.getDesconto(),
                orcamento.getFrete(),
                orcamento.getValorSt(),
                orcamento.calcularTotal()
        );
    }

    public String cnpjFormatado() {
        if (cnpj == null || cnpj.length() != 14) {
            return cnpj;
        }
        return cnpj.replaceAll("(\\d{2})(\\d{3})(\\d{3})(\\d{4})(\\d{2})", "$1.$2.$3/$4-$5");
    }
}