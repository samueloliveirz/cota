package com.samueloliverz.Cota.dto;

import com.samueloliverz.Cota.enums.EtapaManutencao;
import com.samueloliverz.Cota.enums.Setor;
import com.samueloliverz.Cota.enums.StatusManutencao;
import com.samueloliverz.Cota.model.OrdemManutencao;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrdemManutencaoResponse(
        Long id,
        String empresa,
        String comprador,
        String telefone,
        String email,
        List<ItemManutencaoResponse> itens,
        String problemaRelatado,
        String observacao,
        String observacaoInterna,
        Setor setor,
        StatusManutencao status,
        EtapaManutencao etapa,
        BigDecimal totalAprovado,
        String prazo,
        LocalDateTime dataCriacao
) {

    public static OrdemManutencaoResponse from(OrdemManutencao ordem) {
        return new OrdemManutencaoResponse(
                ordem.getId(),
                ordem.getEmpresa(),
                ordem.getComprador(),
                ordem.getTelefone(),
                ordem.getEmail(),
                ordem.getItens().stream().map(ItemManutencaoResponse::from).toList(),
                ordem.getProblemaRelatado(),
                ordem.getObservacao(),
                ordem.getObservacaoInterna(),
                ordem.getSetor(),
                ordem.getStatus(),
                ordem.getEtapa(),
                ordem.calcularTotalAprovado(),
                ordem.getPrazo(),
                ordem.getDataCriacao()
        );
    }

    // Se a ordem voltar de etapa, os valores ficam salvos mas não aparecem
    public BigDecimal valorAtual() {
        return etapa == EtapaManutencao.VALOR_FINAL ? totalAprovado : null;
    }
}