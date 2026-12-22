package com.samueloliverz.Cota.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum EtapaManutencao {
    TESTE("Teste"),
    ORCAMENTO("Orçamento"),
    VALOR_FINAL("Valor final");

    private final String nome;
}