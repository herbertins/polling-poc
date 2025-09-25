-- Inicialização do banco de dados para POC Contratos
-- Este script é executado automaticamente quando o container PostgreSQL inicia

-- Criar schema se não existir
CREATE SCHEMA IF NOT EXISTS contratos_schema;

-- Criar tabela de contratos (mock para POC)
CREATE TABLE IF NOT EXISTS contratos (
    id SERIAL PRIMARY KEY,
    contrato_id VARCHAR(50) UNIQUE NOT NULL,
    cliente_id VARCHAR(50) NOT NULL,
    produto VARCHAR(255) NOT NULL,
    valor_original DECIMAL(15,2) NOT NULL,
    valor_atual DECIMAL(15,2) NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'ATIVO',
    ultima_atualizacao TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    stale BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Criar índices para performance
CREATE INDEX IF NOT EXISTS idx_contratos_cliente_id ON contratos(cliente_id);
CREATE INDEX IF NOT EXISTS idx_contratos_status ON contratos(status);
CREATE INDEX IF NOT EXISTS idx_contratos_stale ON contratos(stale);

-- Inserir dados de exemplo para POC
INSERT INTO contratos (contrato_id, cliente_id, produto, valor_original, valor_atual, status, stale) VALUES
('CONTRATO-001', 'CLIENTE-001', 'Produto Premium', 1500.00, 1450.00, 'ATIVO', FALSE),
('CONTRATO-002', 'CLIENTE-001', 'Produto Standard', 2000.00, 1950.00, 'ATIVO', TRUE),
('CONTRATO-003', 'CLIENTE-001', 'Produto Basic', 1000.00, 980.00, 'ATIVO', FALSE),
('CONTRATO-004', 'CLIENTE-002', 'Produto Premium', 1800.00, 1750.00, 'ATIVO', TRUE),
('CONTRATO-005', 'CLIENTE-002', 'Produto Standard', 1200.00, 1180.00, 'PENDENTE', FALSE)
ON CONFLICT (contrato_id) DO NOTHING;

-- Criar usuário de aplicação se não existir
DO $$
BEGIN
    IF NOT EXISTS (SELECT FROM pg_catalog.pg_roles WHERE rolname = 'poc_app') THEN
        CREATE ROLE poc_app LOGIN PASSWORD 'poc_app_password';
    END IF;
END
$$;

-- Conceder permissões
GRANT USAGE ON SCHEMA contratos_schema TO poc_app;
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA contratos_schema TO poc_app;
GRANT SELECT, INSERT, UPDATE, DELETE ON contratos TO poc_app;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO poc_app;

-- Função para atualizar timestamp automaticamente
CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ language 'plpgsql';

-- Trigger para atualizar updated_at automaticamente
DROP TRIGGER IF EXISTS update_contratos_updated_at ON contratos;
CREATE TRIGGER update_contratos_updated_at
    BEFORE UPDATE ON contratos
    FOR EACH ROW
    EXECUTE FUNCTION update_updated_at_column();

-- Exibir informações de inicialização
\echo 'Database initialized successfully!'
\echo 'Tables created: contratos'
\echo 'Sample data inserted for CLIENTE-001 and CLIENTE-002'
\echo 'Ready for POC testing!'