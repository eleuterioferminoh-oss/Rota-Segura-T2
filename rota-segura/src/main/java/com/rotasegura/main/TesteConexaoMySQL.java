package com.rotasegura.main;

import java.sql.Connection;
import java.sql.SQLException;
import com.rotasegura.util.ConexaoMySQL;

public class TesteConexaoMySQL {
    public static void main(String[] args) {
        try (Connection conexao = ConexaoMySQL.conectar()) {
            System.out.println("MYSQL CONECTADO COM SUCESSO!");
            System.out.println("Banco: " + conexao.getCatalog());
        } catch (SQLException e) {
            System.err.println("ERRO NA CONEXAO COM MYSQL:");
            e.printStackTrace();
        }
    }
}
