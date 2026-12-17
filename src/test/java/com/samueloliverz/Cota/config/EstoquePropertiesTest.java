package com.samueloliverz.Cota.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class EstoquePropertiesTest {

    @Test
    void deveExtrairOIdDoLinkDaPlanilha() {
        assertEquals("abc_123-XYZ", idDe("https://docs.google.com/spreadsheets/d/abc_123-XYZ/edit?gid=0#gid=0"));
        assertEquals("abc_123-XYZ", idDe("https://docs.google.com/spreadsheets/u/0/d/abc_123-XYZ/edit"));
    }

    @Test
    void deveAceitarSoOId() {
        assertEquals("abc_123-XYZ", idDe(" abc_123-XYZ "));
    }

    @Test
    void semPlanilhaNaoFicaConfigurado() {
        assertFalse(new EstoqueProperties("", "{}").configurado());
        assertFalse(new EstoqueProperties(null, "{}").configurado());
    }

    private static String idDe(String valor) {
        return new EstoqueProperties(valor, "{}").planilhaId();
    }
}
