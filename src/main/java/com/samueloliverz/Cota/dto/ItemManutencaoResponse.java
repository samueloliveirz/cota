package com.samueloliverz.Cota.dto;

import com.samueloliverz.Cota.enums.ProdutoManutencao;
import com.samueloliverz.Cota.model.ItemManutencao;

import java.math.BigDecimal;

public record ItemManutencaoResponse(
        Long id,
        ProdutoManutencao produto,
        String codigo,
        Integer quantidade,
        BigDecimal valor,
        boolean aprovado,
        BigDecimal total
) {

    public static ItemManutencaoResponse from(ItemManutencao item) {
        return new ItemManutencaoResponse(item.getId(), item.getProduto(), item.getCodigo(), item.getQuantidade(),
                item.getValor(), item.isAprovado(), item.calcularTotal());
    }
}