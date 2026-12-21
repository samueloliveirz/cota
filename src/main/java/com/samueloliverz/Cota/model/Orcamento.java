package com.samueloliverz.Cota.model;

import com.samueloliverz.Cota.enums.FormaPagamento;
import com.samueloliverz.Cota.enums.StatusOrcamento;
import com.samueloliverz.Cota.enums.TipoOrcamento;
import com.samueloliverz.Cota.enums.TipoRetirada;
import com.samueloliverz.Cota.enums.Setor;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class  Orcamento {

    private static final int DIAS_VALIDADE = 20;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private TipoOrcamento tipo;

    @Column(nullable = false)
    private String empresa;

    @Column(length = 14)
    private String cnpj;

    private String comprador;

    @Column(length = 30)
    private String telefone;

    private String email;

    @Column(precision = 12, scale = 2)
    private BigDecimal desconto;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoRetirada tipoRetirada;

    private String enderecoEnvio;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FormaPagamento formaPagamento;

    @Column(length = 30)
    private String diasFaturamento;

    @Column(precision = 12, scale = 2)
    private BigDecimal frete;

    @Column(precision = 12, scale = 2)
    private BigDecimal valorSt;

    @Column(length = 1000)
    private String observacao;

    @Column(length = 1000)
    private String observacaoInterna;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusOrcamento status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Setor setor;

    private String vendedor;

    @Column(nullable = false)
    private LocalDateTime dataCriacao;

    @Column(nullable = false)
    private boolean baixaEstoqueFeita;

    @OneToMany(mappedBy = "orcamento", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ItemOrcamento> itens = new ArrayList<>();

    @PrePersist
    private void prePersist() {
        dataCriacao = LocalDateTime.now();
        if (status == null) {
            status = StatusOrcamento.ENVIADO;
        }
    }

    public void adicionarItem(ItemOrcamento item) {
        item.setOrcamento(this);
        itens.add(item);
    }

    public BigDecimal calcularSubtotal() {
        BigDecimal subtotal = BigDecimal.ZERO;
        for (ItemOrcamento item : itens) {
            subtotal = subtotal.add(item.calcularTotal());
        }
        return subtotal;
    }

    public BigDecimal calcularTotal() {
        BigDecimal valorFrete = frete != null ? frete : BigDecimal.ZERO;
        BigDecimal valorDesconto = desconto != null ? desconto : BigDecimal.ZERO;
        BigDecimal st = valorSt != null ? valorSt : BigDecimal.ZERO;
        return calcularSubtotal().subtract(valorDesconto).add(valorFrete).add(st);
    }

    public LocalDate getDataValidade() {
        return dataCriacao.toLocalDate().plusDays(DIAS_VALIDADE);
    }
}