-- Script de inicialização para o banco de dados do Serviço de Saldos
-- Este script cria um banco separado do serviço principal

-- Conectar ao banco poc_saldos (deve ser criado manualmente ou via Docker)
\c poc_saldos;

-- Criar tabela principal de saldos
CREATE TABLE IF NOT EXISTS saldos_contratos (
    id BIGSERIAL PRIMARY KEY,
    contrato_id VARCHAR(50) UNIQUE NOT NULL,
    cliente_id VARCHAR(50) NOT NULL,
    saldo_atual DECIMAL(15,2) NOT NULL DEFAULT 0.00,
    limite_credito DECIMAL(15,2) NOT NULL DEFAULT 0.00,
    saldo_disponivel DECIMAL(15,2) NOT NULL DEFAULT 0.00,
    status VARCHAR(20) NOT NULL DEFAULT 'ATIVO',
    ultima_atualizacao TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Criar índices para performance
CREATE INDEX IF NOT EXISTS idx_saldo_contrato_id ON saldos_contratos(contrato_id);
CREATE INDEX IF NOT EXISTS idx_saldo_cliente_id ON saldos_contratos(cliente_id);
CREATE INDEX IF NOT EXISTS idx_saldo_status ON saldos_contratos(status);
CREATE INDEX IF NOT EXISTS idx_saldo_updated_at ON saldos_contratos(ultima_atualizacao);

-- Inserir dados de exemplo correspondentes aos contratos do serviço principal
INSERT INTO saldos_contratos (contrato_id, cliente_id, saldo_atual, limite_credito, saldo_disponivel, status) VALUES
('CONTRATO-001', 'CLIENTE-001', 1450.00, 2000.00, 550.00, 'ATIVO'),
('CONTRATO-002', 'CLIENTE-001', 1950.00, 3000.00, 1050.00, 'ATIVO'),
('CONTRATO-003', 'CLIENTE-001', 980.00, 1500.00, 520.00, 'ATIVO'),
('CONTRATO-004', 'CLIENTE-002', 1750.00, 2500.00, 750.00, 'ATIVO'),
('CONTRATO-005', 'CLIENTE-002', 1180.00, 1800.00, 620.00, 'ATIVO')
ON CONFLICT (contrato_id) DO UPDATE SET
    saldo_atual = EXCLUDED.saldo_atual,
    limite_credito = EXCLUDED.limite_credito,
    saldo_disponivel = EXCLUDED.saldo_disponivel,
    ultima_atualizacao = CURRENT_TIMESTAMP;

-- Inserir alguns contratos adicionais para demonstração
INSERT INTO saldos_contratos (contrato_id, cliente_id, saldo_atual, limite_credito, saldo_disponivel, status) VALUES
('CONTRATO-006', 'CLIENTE-003', 500.00, 1000.00, 500.00, 'ATIVO'),
('CONTRATO-007', 'CLIENTE-003', 2300.00, 2500.00, 200.00, 'ATIVO'),
('CONTRATO-008', 'CLIENTE-004', 50.00, 800.00, 750.00, 'ATIVO'),
('CONTRATO-009', 'CLIENTE-004', 1900.00, 2000.00, 100.00, 'ATIVO'),
('CONTRATO-010', 'CLIENTE-005', 3500.00, 3500.00, 0.00, 'BLOQUEADO')
ON CONFLICT (contrato_id) DO NOTHING;

-- Função para atualizar automaticamente o saldo disponível
CREATE OR REPLACE FUNCTION update_saldo_disponivel()
RETURNS TRIGGER AS $$
BEGIN
    NEW.saldo_disponivel = NEW.limite_credito - NEW.saldo_atual;
    
    -- Atualizar status baseado no saldo disponível
    IF NEW.saldo_disponivel < 0 THEN
        NEW.status = 'BLOQUEADO';
    ELSIF OLD.status = 'BLOQUEADO' AND NEW.saldo_disponivel >= 0 THEN
        NEW.status = 'ATIVO';
    END IF;
    
    NEW.ultima_atualizacao = CURRENT_TIMESTAMP;
    
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- Trigger para cálculo automático
DROP TRIGGER IF EXISTS trigger_update_saldo_disponivel ON saldos_contratos;
CREATE TRIGGER trigger_update_saldo_disponivel
    BEFORE UPDATE ON saldos_contratos
    FOR EACH ROW
    WHEN (OLD.saldo_atual IS DISTINCT FROM NEW.saldo_atual OR 
          OLD.limite_credito IS DISTINCT FROM NEW.limite_credito)
    EXECUTE FUNCTION update_saldo_disponivel();

-- Trigger para INSERT
DROP TRIGGER IF EXISTS trigger_insert_saldo_disponivel ON saldos_contratos;
CREATE TRIGGER trigger_insert_saldo_disponivel
    BEFORE INSERT ON saldos_contratos
    FOR EACH ROW
    EXECUTE FUNCTION update_saldo_disponivel();

-- Criar função para simular flutuação de saldos
CREATE OR REPLACE FUNCTION simular_flutuacao_saldos()
RETURNS void AS $$
DECLARE
    rec RECORD;
    variacao DECIMAL(15,2);
    novo_saldo DECIMAL(15,2);
BEGIN
    FOR rec IN SELECT * FROM saldos_contratos WHERE status = 'ATIVO' LOOP
        -- Variação aleatória de +/- 10%
        variacao := rec.saldo_atual * (random() - 0.5) * 0.2;
        novo_saldo := rec.saldo_atual + variacao;
        
        -- Garantir que o saldo não fique negativo
        IF novo_saldo < 0 THEN
            novo_saldo := 0;
        END IF;
        
        UPDATE saldos_contratos 
        SET saldo_atual = novo_saldo
        WHERE id = rec.id;
    END LOOP;
END;
$$ LANGUAGE plpgsql;

-- Conceder permissões ao usuário poc
GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA public TO poc;
GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA public TO poc;
GRANT EXECUTE ON ALL FUNCTIONS IN SCHEMA public TO poc;

-- Exibir estatísticas
SELECT 
    COUNT(*) as total_contratos,
    COUNT(CASE WHEN status = 'ATIVO' THEN 1 END) as contratos_ativos,
    COUNT(CASE WHEN status = 'BLOQUEADO' THEN 1 END) as contratos_bloqueados,
    SUM(saldo_atual) as saldo_total,
    SUM(limite_credito) as limite_total,
    SUM(saldo_disponivel) as saldo_disponivel_total
FROM saldos_contratos;

\echo 'Base de dados do Serviço de Saldos inicializada com sucesso!'
\echo 'Total de contratos inseridos:'
SELECT COUNT(*) FROM saldos_contratos;