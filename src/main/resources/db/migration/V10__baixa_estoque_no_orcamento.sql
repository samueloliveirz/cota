ALTER TABLE orcamento ADD COLUMN baixa_estoque_feita BOOLEAN NOT NULL DEFAULT FALSE;

-- Orçamentos fechados antes do inventário já saíram do estoque contado; não podem dar baixa de novo.
UPDATE orcamento SET baixa_estoque_feita = TRUE WHERE status = 'FECHADO';