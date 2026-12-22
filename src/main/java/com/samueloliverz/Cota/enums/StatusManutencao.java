package com.samueloliverz.Cota.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum StatusManutencao {
    AGUARDANDO("Aguardando"),
    APROVADO("Aprovado"),
    NAO_APROVADO("Não aprovado"),
    FINALIZADO("Finalizado");

    private final String nome;
}