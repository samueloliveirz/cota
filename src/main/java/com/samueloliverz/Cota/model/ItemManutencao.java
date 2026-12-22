package com.samueloliverz.Cota.model;

import com.samueloliverz.Cota.enums.ProdutoManutencao;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class ItemManutencao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ProdutoManutencao produto;

    private String codigo;

    @Column(nullable = false)
    private Integer quantidade;

    @Column(precision = 12, scale = 2)
    private BigDecimal valor;

    @Column(nullable = false)
    private boolean aprovado = true;

    public BigDecimal calcularTotal() {
        return valor == null ? null : valor.multiply(BigDecimal.valueOf(quantidade));
    }

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ordem_id", nullable = false)
    private OrdemManutencao ordem;
}