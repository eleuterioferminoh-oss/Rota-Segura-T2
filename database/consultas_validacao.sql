USE rota_segura;

-- Quantidade de registros por tabela.
SELECT 'clientes' AS tabela, COUNT(*) AS total FROM clientes
UNION ALL
SELECT 'veiculos', COUNT(*) FROM veiculos
UNION ALL
SELECT 'contratos', COUNT(*) FROM contratos;

-- Contratos ativos e situação dos veículos.
SELECT
    SUM(CASE WHEN ativo = TRUE THEN 1 ELSE 0 END) AS contratos_ativos,
    SUM(CASE WHEN ativo = FALSE THEN 1 ELSE 0 END) AS contratos_fechados
FROM contratos;

SELECT status, COUNT(*) AS total
FROM veiculos
GROUP BY status
ORDER BY status;

-- Deve retornar zero linhas: veículos ocupados sem contrato ativo.
SELECT v.placa, v.status
FROM veiculos v
LEFT JOIN contratos c
    ON c.placa_veiculo = v.placa AND c.ativo = TRUE
WHERE v.status = 'OCUPADO'
  AND c.id IS NULL;

-- Deve retornar zero linhas: contratos ativos com veículo não ocupado.
SELECT c.id, c.placa_veiculo, v.status
FROM contratos c
JOIN veiculos v ON v.placa = c.placa_veiculo
WHERE c.ativo = TRUE
  AND v.status <> 'OCUPADO';

-- Deve retornar zero linhas: mais de um contrato ativo para o mesmo veículo.
SELECT placa_veiculo, COUNT(*) AS contratos_ativos
FROM contratos
WHERE ativo = TRUE
GROUP BY placa_veiculo
HAVING COUNT(*) > 1;
