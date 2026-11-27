package com.rotasegura.dao;

import com.rotasegura.exception.ClienteInvalidoException;
import com.rotasegura.model.Cliente;
import com.rotasegura.util.ConexaoMySQL;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Acesso aos dados de clientes no MySQL. */
public class ClienteDAO {

    public void inserir(Cliente cliente) throws SQLException {
        String sql = "INSERT INTO clientes (cpf, nome, telefone, email, idade) VALUES (?, ?, ?, ?, ?)";
        try (Connection conexao = ConexaoMySQL.conectar();
             PreparedStatement comando = conexao.prepareStatement(sql)) {
            preencherComando(comando, cliente);
            comando.executeUpdate();
        }
    }

    public Optional<Cliente> buscarPorCpf(String cpf) throws SQLException {
        String sql = "SELECT cpf, nome, telefone, email, idade FROM clientes WHERE cpf = ?";
        try (Connection conexao = ConexaoMySQL.conectar();
             PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setString(1, limparCpf(cpf));
            try (ResultSet resultado = comando.executeQuery()) {
                if (resultado.next()) return Optional.of(mapear(resultado));
                return Optional.empty();
            }
        }
    }

    public List<Cliente> listarTodos() throws SQLException {
        String sql = "SELECT cpf, nome, telefone, email, idade FROM clientes ORDER BY nome";
        List<Cliente> clientes = new ArrayList<>();
        try (Connection conexao = ConexaoMySQL.conectar();
             PreparedStatement comando = conexao.prepareStatement(sql);
             ResultSet resultado = comando.executeQuery()) {
            while (resultado.next()) clientes.add(mapear(resultado));
        }
        return clientes;
    }

    public void atualizar(String cpfOriginal, Cliente cliente) throws SQLException {
        String sql = "UPDATE clientes SET cpf = ?, nome = ?, telefone = ?, email = ?, idade = ? WHERE cpf = ?";
        try (Connection conexao = ConexaoMySQL.conectar();
             PreparedStatement comando = conexao.prepareStatement(sql)) {
            preencherComando(comando, cliente);
            comando.setString(6, limparCpf(cpfOriginal));
            if (comando.executeUpdate() == 0) {
                throw new SQLException("Cliente nao encontrado para atualizacao.");
            }
        }
    }

    public void excluir(String cpf) throws SQLException {
        String sql = "DELETE FROM clientes WHERE cpf = ?";
        try (Connection conexao = ConexaoMySQL.conectar();
             PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setString(1, limparCpf(cpf));
            if (comando.executeUpdate() == 0) {
                throw new SQLException("Cliente nao encontrado para exclusao.");
            }
        }
    }

    private void preencherComando(PreparedStatement comando, Cliente cliente) throws SQLException {
        comando.setString(1, cliente.getCpf());
        comando.setString(2, cliente.getNome());
        comando.setString(3, cliente.getTelefone());
        comando.setString(4, cliente.getEmail());
        comando.setInt(5, cliente.getIdade());
    }

    private Cliente mapear(ResultSet resultado) throws SQLException {
        try {
            return new Cliente(resultado.getString("cpf"), resultado.getString("nome"),
                    resultado.getString("telefone"), resultado.getString("email"),
                    resultado.getInt("idade"));
        } catch (ClienteInvalidoException e) {
            throw new SQLException("O banco contem um cliente com dados invalidos.", e);
        }
    }

    private String limparCpf(String cpf) {
        return cpf == null ? "" : cpf.replaceAll("[^0-9]", "");
    }
}
