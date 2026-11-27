CREATE DATABASE IF NOT EXISTS rota_segura
CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE rota_segura;

CREATE TABLE IF NOT EXISTS clientes (
    cpf VARCHAR(11) PRIMARY KEY,
    nome VARCHAR(120) NOT NULL,
    telefone VARCHAR(20) NOT NULL,
    email VARCHAR(150) NOT NULL,
    idade INT NOT NULL,
    CONSTRAINT chk_cliente_idade CHECK (idade >= 18 AND idade <= 120)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS veiculos (
    placa VARCHAR(8) PRIMARY KEY,
    categoria ENUM('Popular', 'Sedan', 'SUV') NOT NULL,
    marca VARCHAR(80) NOT NULL,
    modelo VARCHAR(100) NOT NULL,
    ano INT NOT NULL,
    quilometragem DECIMAL(12,2) NOT NULL DEFAULT 0,
    status ENUM('DISPONIVEL', 'OCUPADO', 'MANUTENCAO') NOT NULL DEFAULT 'DISPONIVEL',
    CONSTRAINT chk_veiculo_ano CHECK (ano >= 1990),
    CONSTRAINT chk_veiculo_km CHECK (quilometragem >= 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS contratos (
    id CHAR(8) PRIMARY KEY,
    cpf_cliente VARCHAR(11) NOT NULL,
    placa_veiculo VARCHAR(8) NOT NULL,
    data_inicio DATE NOT NULL,
    data_fim_prevista DATE NOT NULL,
    data_devolucao DATE NULL,
    valor_diarias DECIMAL(12,2) NOT NULL,
    valor_seguro DECIMAL(12,2) NOT NULL,
    valor_manutencao DECIMAL(12,2) NOT NULL,
    valor_total DECIMAL(12,2) NOT NULL,
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_contrato_cliente FOREIGN KEY (cpf_cliente) REFERENCES clientes(cpf)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_contrato_veiculo FOREIGN KEY (placa_veiculo) REFERENCES veiculos(placa)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT chk_contrato_datas CHECK (data_fim_prevista > data_inicio),
    INDEX idx_contratos_cliente (cpf_cliente),
    INDEX idx_contratos_veiculo (placa_veiculo),
    INDEX idx_contratos_ativos (ativo)
) ENGINE=InnoDB;

SHOW TABLES;
