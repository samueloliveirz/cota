package com.samueloliverz.Cota.dto;

public record ProdutoPlanilhaResponse(
        String marca,
        String codigo,
        String descricao,
        String ncm,
        String rotulo
) {
    // O rótulo é o que vai pro campo Código do orçamento: "Winters PFQ913ZRR1RR11 Manometro 60 bar"
    public static ProdutoPlanilhaResponse de(String marca, String codigo, String descricao, String ncm) {
        String rotulo = String.join(" ", marca, codigo, descricao).replaceAll("\\s+", " ").trim();
        return new ProdutoPlanilhaResponse(marca, codigo, descricao, ncm, rotulo);
    }
}