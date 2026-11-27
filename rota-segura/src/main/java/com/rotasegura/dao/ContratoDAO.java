package com.rotasegura.dao;

import com.rotasegura.model.Cliente;
import com.rotasegura.model.Contrato;
import com.rotasegura.model.StatusVeiculo;
import com.rotasegura.model.Veiculo;
import com.rotasegura.util.ConexaoMySQL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;

/** Persistência de contratos e operações transacionais de locação/devolução. */
public class ContratoDAO {

    public List<Contrato> listarTodos(List<Cliente> clientes, List<Veiculo> veiculos) throws SQLException {
        Map<String, Cliente> porCpf = new HashMap<>();
        Map<String, Veiculo> porPlaca = new HashMap<>();
        for (Cliente c : clientes) porCpf.put(c.getCpf(), c);
        for (Veiculo v : veiculos) porPlaca.put(v.getPlaca(), v);
        String sql = "SELECT id, cpf_cliente, placa_veiculo, data_inicio, data_fim_prevista, "
                + "data_devolucao, valor_diarias, valor_seguro, valor_manutencao, valor_total, ativo "
                + "FROM contratos ORDER BY data_inicio, id";
        List<Contrato> lista = new ArrayList<>();
        Set<String> placasComContratoAtivo = new HashSet<>();
        try (Connection con = ConexaoMySQL.conectar();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Cliente cliente = porCpf.get(rs.getString("cpf_cliente"));
                Veiculo veiculo = porPlaca.get(rs.getString("placa_veiculo"));
                if (cliente == null || veiculo == null)
                    throw new SQLException("Contrato " + rs.getString("id") + " referencia cliente ou veículo inexistente.");
                boolean ativo = rs.getBoolean("ativo");
                if (ativo) {
                    if (!placasComContratoAtivo.add(veiculo.getPlaca()))
                        throw new SQLException("Mais de um contrato ativo para o veículo " + veiculo.getPlaca() + ".");
                    if (veiculo.getStatus() != StatusVeiculo.OCUPADO)
                        throw new SQLException("O veículo " + veiculo.getPlaca() + " possui contrato ativo, mas não está marcado como OCUPADO.");
                }
                java.sql.Date devolucao = rs.getDate("data_devolucao");
                Contrato c = Contrato.reconstruir(rs.getString("id"), cliente, veiculo,
                        rs.getDate("data_inicio").toLocalDate(), rs.getDate("data_fim_prevista").toLocalDate(),
                        devolucao == null ? null : devolucao.toLocalDate(),
                        rs.getBigDecimal("valor_diarias").doubleValue(),
                        rs.getBigDecimal("valor_seguro").doubleValue(),
                        rs.getBigDecimal("valor_manutencao").doubleValue(),
                        rs.getBigDecimal("valor_total").doubleValue(), ativo);
                lista.add(c);
            }
        } catch (IllegalArgumentException e) {
            throw new SQLException("Existe um contrato inválido no banco de dados.", e);
        }
        for (Veiculo veiculo : veiculos) {
            if (veiculo.getStatus() == StatusVeiculo.OCUPADO
                    && !placasComContratoAtivo.contains(veiculo.getPlaca())) {
                throw new SQLException("O veículo " + veiculo.getPlaca()
                        + " está OCUPADO, mas não possui contrato ativo.");
            }
        }
        return lista;
    }

    /** Insere contrato e ocupa o veículo na mesma transação, com bloqueio da linha. */
    public void abrirLocacao(Contrato contrato) throws SQLException {
        String placa = contrato.getVeiculo().getPlaca();
        try (Connection con = ConexaoMySQL.conectar()) {
            con.setAutoCommit(false);
            try {
                String status;
                try (PreparedStatement lock = con.prepareStatement(
                        "SELECT status FROM veiculos WHERE placa = ? FOR UPDATE")) {
                    lock.setString(1, placa);
                    try (ResultSet rs = lock.executeQuery()) {
                        if (!rs.next()) throw new SQLException("Veículo não encontrado.");
                        status = rs.getString("status");
                    }
                }
                if (!StatusVeiculo.DISPONIVEL.name().equals(status))
                    throw new SQLException("Veículo não está disponível para locação.");
                try (PreparedStatement ativos = con.prepareStatement(
                        "SELECT COUNT(*) FROM contratos WHERE placa_veiculo = ? AND ativo = TRUE")) {
                    ativos.setString(1, placa);
                    try (ResultSet rs = ativos.executeQuery()) {
                        rs.next();
                        if (rs.getInt(1) > 0) throw new SQLException("Já existe locação ativa para este veículo.");
                    }
                }
                inserir(con, contrato);
                try (PreparedStatement update = con.prepareStatement(
                        "UPDATE veiculos SET status = 'OCUPADO' WHERE placa = ? AND status = 'DISPONIVEL'")) {
                    update.setString(1, placa);
                    if (update.executeUpdate() != 1) throw new SQLException("Não foi possível reservar o veículo.");
                }
                con.commit();
            } catch (SQLException | RuntimeException e) {
                try { con.rollback(); } catch (SQLException rollback) { e.addSuppressed(rollback); }
                throw e;
            } finally {
                try { con.setAutoCommit(true); } catch (SQLException ignored) { }
            }
        }
    }

    /** Fecha o contrato e libera o veículo em uma única transação. */
    public void devolver(Contrato contrato) throws SQLException {
        try (Connection con = ConexaoMySQL.conectar()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE contratos SET data_devolucao = ?, valor_diarias = ?, valor_seguro = ?, "
                        + "valor_manutencao = ?, valor_total = ?, ativo = FALSE WHERE id = ? AND ativo = TRUE")) {
                    ps.setDate(1, java.sql.Date.valueOf(contrato.getDataDevolucao()));
                    ps.setBigDecimal(2, java.math.BigDecimal.valueOf(contrato.getValorDiarias()));
                    ps.setBigDecimal(3, java.math.BigDecimal.valueOf(contrato.getValorSeguro()));
                    ps.setBigDecimal(4, java.math.BigDecimal.valueOf(contrato.getValorManutencao()));
                    ps.setBigDecimal(5, java.math.BigDecimal.valueOf(contrato.getValorTotal()));
                    ps.setString(6, contrato.getId());
                    if (ps.executeUpdate() != 1) throw new SQLException("Contrato não encontrado ou já devolvido.");
                }
                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE veiculos SET status = 'DISPONIVEL' WHERE placa = ? AND status = 'OCUPADO'")) {
                    ps.setString(1, contrato.getVeiculo().getPlaca());
                    if (ps.executeUpdate() != 1) throw new SQLException("Não foi possível liberar o veículo.");
                }
                con.commit();
            } catch (SQLException | RuntimeException e) {
                try { con.rollback(); } catch (SQLException rollback) { e.addSuppressed(rollback); }
                throw e;
            } finally {
                try { con.setAutoCommit(true); } catch (SQLException ignored) { }
            }
        }
    }

    private void inserir(Connection con, Contrato c) throws SQLException {
        String sql = "INSERT INTO contratos (id, cpf_cliente, placa_veiculo, data_inicio, data_fim_prevista, "
                + "data_devolucao, valor_diarias, valor_seguro, valor_manutencao, valor_total, ativo) "
                + "VALUES (?, ?, ?, ?, ?, NULL, ?, ?, ?, ?, TRUE)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, c.getId());
            ps.setString(2, c.getCliente().getCpf());
            ps.setString(3, c.getVeiculo().getPlaca());
            ps.setDate(4, java.sql.Date.valueOf(c.getDataInicio()));
            ps.setDate(5, java.sql.Date.valueOf(c.getDataFimPrevista()));
            ps.setBigDecimal(6, java.math.BigDecimal.valueOf(c.getValorDiarias()));
            ps.setBigDecimal(7, java.math.BigDecimal.valueOf(c.getValorSeguro()));
            ps.setBigDecimal(8, java.math.BigDecimal.valueOf(c.getValorManutencao()));
            ps.setBigDecimal(9, java.math.BigDecimal.valueOf(c.getValorTotal()));
            ps.executeUpdate();
        }
    }
}
