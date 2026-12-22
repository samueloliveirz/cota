ALTER TABLE ordem_manutencao ADD COLUMN etapa VARCHAR(20) NOT NULL DEFAULT 'TESTE';
ALTER TABLE ordem_manutencao ALTER COLUMN etapa DROP DEFAULT;

ALTER TABLE ordem_manutencao ADD COLUMN prazo VARCHAR(30);

-- Cada equipamento tem o próprio valor, e o cliente pode aprovar só alguns
ALTER TABLE item_manutencao ADD COLUMN valor NUMERIC(12, 2);
ALTER TABLE item_manutencao ADD COLUMN aprovado BOOLEAN NOT NULL DEFAULT TRUE;

-- A manutenção deixa de usar os status do orçamento
UPDATE ordem_manutencao
SET status = CASE status
                 WHEN 'FECHADO' THEN 'FINALIZADO'
                 WHEN 'NAO_FECHADO' THEN 'NAO_APROVADO'
                 WHEN 'ENVIADO' THEN 'AGUARDANDO'
                 WHEN 'AGUARDADO' THEN 'AGUARDANDO'
                 ELSE status
    END;