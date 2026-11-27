package com.rotasegura.dao;

import com.rotasegura.exception.VeiculoInvalidoException;
import com.rotasegura.model.Popular;
import com.rotasegura.model.SUV;
import com.rotasegura.model.Sedan;
import com.rotasegura.model.StatusVeiculo;
import com.rotasegura.model.Veiculo;
import com.rotasegura.util.ConexaoMySQL;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Acesso aos dados da frota no MySQL, preservando o tipo concreto do veiculo. */
public class VeiculoDAO {

    public void inserir(Veiculo veiculo) throws SQLException {
        String sql = "INSERT INTO veiculos (placa, categoria, marca, modelo, ano, quilometragem, status) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conexao = ConexaoMySQL.conectar();
             PreparedStatement comando = conexao.prepareStatement(sql)) {
            preencherComando(comando, veiculo);
            comando.executeUpdate();
        }
    }

    public Optional<Veiculo> buscarPorPlaca(String placa) throws SQLException {
        String sql = "SELECT placa, categoria, marca, modelo, ano, quilometragem, status "
                + "FROM veiculos WHERE placa = ?";
        try (Connection conexao = ConexaoMySQL.conectar();
             PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setString(1, limparPlaca(placa));
            try (ResultSet resultado = comando.executeQuery()) {
                if (resultado.next()) return Optional.of(mapear(resultado));
                return Optional.empty();
            }
        }
    }

    public List<Veiculo> listarTodos() throws SQLException {
        String sql = "SELECT placa, categoria, marca, modelo, ano, quilometragem, status "
                + "FROM veiculos ORDER BY placa";
        List<Veiculo> veiculos = new ArrayList<>();
        try (Connection conexao = ConexaoMySQL.conectar();
             PreparedStatement comando = conexao.prepareStatement(sql);
             ResultSet resultado = comando.executeQuery()) {
            while (resultado.next()) veiculos.add(mapear(resultado));
        }
        return veiculos;
    }

    public void atualizar(String placaOriginal, Veiculo veiculo) throws SQLException {
        // A edição cadastral não deve alterar o status operacional do veículo.
        // O status é controlado exclusivamente pelas operações de manutenção,
        // abertura de locação e devolução.
        String sql = "UPDATE veiculos SET placa = ?, categoria = ?, marca = ?, modelo = ?, ano = ?, "
                + "quilometragem = ? WHERE placa = ?";
        try (Connection conexao = ConexaoMySQL.conectar();
             PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setString(1, veiculo.getPlaca());
            comando.setString(2, veiculo.getCategoria());
            comando.setString(3, veiculo.getMarca());
            comando.setString(4, veiculo.getModelo());
            comando.setInt(5, veiculo.getAno());
            comando.setBigDecimal(6, BigDecimal.valueOf(veiculo.getQuilometragem()));
            comando.setString(7, limparPlaca(placaOriginal));
            if (comando.executeUpdate() == 0) {
                throw new SQLException("Veiculo nao encontrado para atualizacao.");
            }
        }
    }

    public void atualizarStatus(String placa, StatusVeiculo status) throws SQLException {
        String sql = "UPDATE veiculos SET status = ? WHERE placa = ?";
        try (Connection conexao = ConexaoMySQL.conectar();
             PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setString(1, status.name());
            comando.setString(2, limparPlaca(placa));
            if (comando.executeUpdate() == 0) {
                throw new SQLException("Veiculo nao encontrado para atualizar o status.");
            }
        }
    }

    public void excluir(String placa) throws SQLException {
        String sql = "DELETE FROM veiculos WHERE placa = ?";
        try (Connection conexao = ConexaoMySQL.conectar();
             PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setString(1, limparPlaca(placa));
            if (comando.executeUpdate() == 0) {
                throw new SQLException("Veiculo nao encontrado para exclusao.");
            }
        }
    }

    private void preencherComando(PreparedStatement comando, Veiculo veiculo) throws SQLException {
        comando.setString(1, veiculo.getPlaca());
        comando.setString(2, veiculo.getCategoria());
        comando.setString(3, veiculo.getMarca());
        comando.setString(4, veiculo.getModelo());
        comando.setInt(5, veiculo.getAno());
        comando.setBigDecimal(6, BigDecimal.valueOf(veiculo.getQuilometragem()));
        comando.setString(7, veiculo.getStatus().name());
    }

    private Veiculo mapear(ResultSet resultado) throws SQLException {
        try {
            String placa = resultado.getString("placa");
            String categoria = resultado.getString("categoria");
            String marca = resultado.getString("marca");
            String modelo = resultado.getString("modelo");
            int ano = resultado.getInt("ano");
            double km = resultado.getBigDecimal("quilometragem").doubleValue();
            Veiculo veiculo;
            switch (categoria) {
                case "Popular" -> veiculo = new Popular(placa, marca, modelo, ano, km);
                case "Sedan" -> veiculo = new Sedan(placa, marca, modelo, ano, km);
                case "SUV" -> veiculo = new SUV(placa, marca, modelo, ano, km);
                default -> throw new SQLException("Categoria de veiculo desconhecida: " + categoria);
            }
            veiculo.setStatus(StatusVeiculo.valueOf(resultado.getString("status")));
            return veiculo;
        } catch (VeiculoInvalidoException | IllegalArgumentException e) {
            throw new SQLException("O banco contem um veiculo com dados invalidos.", e);
        }
    }

    private String limparPlaca(String placa) {
        return placa == null ? "" : placa.trim().toUpperCase().replaceAll("[^A-Z0-9]", "");
    }
}
