package com.samueloliverz.Cota.model;

import com.samueloliverz.Cota.enums.EtapaManutencao;
import com.samueloliverz.Cota.enums.Setor;
import com.samueloliverz.Cota.enums.StatusManutencao;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class OrdemManutencao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String empresa;

    private String comprador;

    private String telefone;

    private String email;

    @OneToMany(mappedBy = "ordem", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ItemManutencao> itens = new ArrayList<>();

    @Column(nullable = false, length = 1000)
    private String problemaRelatado;

    @Column(length = 1000)
    private String observacao;

    @Column(length = 1000)
    private String observacaoInterna;

    @Column(nullable = false)
    private LocalDateTime dataCriacao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Setor setor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusManutencao status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EtapaManutencao etapa;

    @Column(length = 30)
    private String prazo;

    @PrePersist
    public void prePersist() {
        this.dataCriacao = LocalDateTime.now();
        if (status == null) {
            status = StatusManutencao.AGUARDANDO;
        }
        if (etapa == null) {
            etapa = EtapaManutencao.TESTE;
        }
    }

    public void adicionarItem(ItemManutencao item) {
        item.setOrdem(this);
        itens.add(item);
    }

    public BigDecimal calcularTotalAprovado() {
        return itens.stream()
                .filter(ItemManutencao::isAprovado)
                .map(ItemManutencao::calcularTotal)
                .filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public void substituirItens(List<ItemManutencao> novos) {
        itens.clear();
        novos.forEach(this::adicionarItem);
    }
}