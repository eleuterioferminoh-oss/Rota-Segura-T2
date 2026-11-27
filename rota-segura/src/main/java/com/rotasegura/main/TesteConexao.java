package com.rotasegura.main;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.SQLException;

import com.rotasegura.util.ConexaoMySQL;

public class TesteConexao {

    public static void main(String[] args) {
        try (Connection conexao = ConexaoMySQL.conectar()) {
            DatabaseMetaData dados = conexao.getMetaData();
            System.out.println("Conexao com MySQL realizada com sucesso!");
            System.out.println("Banco: " + conexao.getCatalog());
            System.out.println("Driver: " + dados.getDriverName());
            System.out.println("Versao: " + dados.getDriverVersion());
        } catch (SQLException e) {
            System.out.println("Nao foi possivel conectar ao MySQL.");
            System.out.println("Detalhes: " + e.getMessage());
        }
    }
}
