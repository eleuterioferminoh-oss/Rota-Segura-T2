package com.rotasegura.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Conexao JDBC local. As credenciais sao lidas de variaveis de ambiente. */
public final class ConexaoMySQL {
    private static final String URL = "jdbc:mysql://localhost:3306/rota_segura"
            + "?useSSL=false&serverTimezone=America/Sao_Paulo&allowPublicKeyRetrieval=true";
    private ConexaoMySQL() { }

    public static Connection conectar() throws SQLException {
        String usuario = System.getenv("ROTA_SEGURA_DB_USER");
        String senha = System.getenv("ROTA_SEGURA_DB_PASSWORD");
        if (usuario == null || usuario.isBlank() || senha == null) {
            throw new SQLException("Configure ROTA_SEGURA_DB_USER e ROTA_SEGURA_DB_PASSWORD.");
        }
        return DriverManager.getConnection(URL, usuario, senha);
    }
}
