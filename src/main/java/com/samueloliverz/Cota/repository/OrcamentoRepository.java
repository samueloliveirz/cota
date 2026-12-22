package com.samueloliverz.Cota.repository;

import com.samueloliverz.Cota.enums.Setor;
import com.samueloliverz.Cota.enums.StatusOrcamento;
import com.samueloliverz.Cota.model.Orcamento;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface OrcamentoRepository extends JpaRepository<Orcamento, Long> {

        List<Orcamento> findBySetor(Setor setor);

        List<Orcamento> findByCnpjOrderByDataCriacaoDesc(String cnpj);

        List<Orcamento> findByCnpjAndSetorOrderByDataCriacaoDesc(String cnpj, Setor setor);

        boolean existsByCnpjAndStatus(String cnpj, StatusOrcamento status);

        // Setor e status chegam como lista pra evitar "parâmetro IS NULL", que o Postgres às vezes não aceita com enum
        @Query("""
                SELECT o FROM Orcamento o
                WHERE o.setor IN :setores
                  AND o.status IN :status
                  AND (:termo = ''
                       OR CAST(o.id AS String) = :termo
                       OR LOWER(o.empresa) LIKE :parecido
                       OR LOWER(o.comprador) LIKE :parecido
                       OR LOWER(o.email) LIKE :parecido
                       OR o.telefone LIKE :parecido
                       OR (:digitos <> '' AND o.cnpj LIKE :cnpjParecido)
                       OR EXISTS (SELECT 1 FROM ItemOrcamento i
                                  WHERE i.orcamento = o
                                    AND (LOWER(i.produto) LIKE :parecido OR LOWER(i.codigo) LIKE :parecido)))
                """)
        Page<Orcamento> buscar(@Param("termo") String termo,
                               @Param("parecido") String parecido,
                               @Param("digitos") String digitos,
                               @Param("cnpjParecido") String cnpjParecido,
                               @Param("setores") List<Setor> setores,
                               @Param("status") List<StatusOrcamento> status,
                               Pageable pageable);

        long countBySetor(Setor setor);

        long countByStatus(StatusOrcamento status);

        long countBySetorAndStatus(Setor setor, StatusOrcamento status);
}