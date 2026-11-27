package com.rotasegura.main;

import com.rotasegura.dao.ClienteDAO;
import com.rotasegura.dao.ContratoDAO;
import com.rotasegura.dao.VeiculoDAO;
import com.rotasegura.model.Contrato;
import com.rotasegura.model.StatusVeiculo;
import com.rotasegura.model.Veiculo;
import com.rotasegura.util.ConexaoMySQL;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Diagnóstico de integração com MySQL. É somente leitura: não cadastra,
 * atualiza nem exclui registros, portanto pode ser executado no banco real.
 */
public final class TesteIntegracaoMySQL {
    private TesteIntegracaoMySQL() { }

    public static void main(String[] args) {
        try {
            executarDiagnostico();
        } catch (Exception e) {
            System.err.println("TESTE DE INTEGRACAO MYSQL FALHOU: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }

    private static void executarDiagnostico() throws SQLException {
        try (Connection conexao = ConexaoMySQL.conectar()) {
            if (!"rota_segura".equalsIgnoreCase(conexao.getCatalog())) {
                throw new SQLException("O schema conectado não é rota_segura: " + conexao.getCatalog());
            }
            DatabaseMetaData meta = conexao.getMetaData();
            exigirTabela(meta, "clientes");
            exigirTabela(meta, "veiculos");
            exigirTabela(meta, "contratos");
            System.out.println("[OK] Conexão e schema rota_segura.");
            System.out.println("[OK] Tabelas clientes, veiculos e contratos encontradas.");
            System.out.println("Servidor: " + meta.getDatabaseProductVersion());
        }

        ClienteDAO clienteDAO = new ClienteDAO();
        VeiculoDAO veiculoDAO = new VeiculoDAO();
        ContratoDAO contratoDAO = new ContratoDAO();
        var clientes = clienteDAO.listarTodos();
        List<Veiculo> veiculos = veiculoDAO.listarTodos();
        List<Contrato> contratos = contratoDAO.listarTodos(clientes, veiculos);

        Set<String> cpfs = new HashSet<>();
        clientes.forEach(c -> {
            if (!cpfs.add(c.getCpf())) throw new IllegalStateException("CPF duplicado no resultado do banco.");
        });
        Set<String> placas = new HashSet<>();
        veiculos.forEach(v -> {
            if (!placas.add(v.getPlaca())) throw new IllegalStateException("Placa duplicada no resultado do banco.");
        });
        long ativos = contratos.stream().filter(Contrato::isAtivo).count();
        long fechados = contratos.size() - ativos;
        long ocupados = veiculos.stream().filter(v -> v.getStatus() == StatusVeiculo.OCUPADO).count();
        if (ativos != ocupados) {
            throw new IllegalStateException("Quantidade de contratos ativos (" + ativos
                    + ") diferente da quantidade de veículos ocupados (" + ocupados + ").");
        }
        System.out.println("[OK] Leitura dos DAOs concluída.");
        System.out.println("Clientes: " + clientes.size());
        System.out.println("Veículos: " + veiculos.size());
        System.out.println("Contratos: " + contratos.size());
        System.out.println("Contratos ativos: " + ativos);
        System.out.println("Contratos fechados: " + fechados);
        System.out.println("Veículos ocupados: " + ocupados);
        System.out.println("TESTE DE INTEGRACAO MYSQL OK (somente leitura).");
    }

    private static void exigirTabela(DatabaseMetaData meta, String tabela) throws SQLException {
        try (ResultSet rs = meta.getTables("rota_segura", null, tabela, new String[] {"TABLE"})) {
            if (!rs.next()) throw new SQLException("Tabela obrigatória não encontrada: " + tabela);
        }
    }
}
