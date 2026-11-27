package com.rotasegura.migracao;

import com.rotasegura.model.Cliente;
import com.rotasegura.model.Contrato;
import com.rotasegura.model.StatusVeiculo;
import com.rotasegura.model.Veiculo;
import com.rotasegura.service.PersistenciaService;
import com.rotasegura.util.ConexaoMySQL;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Importacao controlada dos arquivos .dat para o MySQL.
 * A importacao so ocorre com --executar e somente quando as tres tabelas
 * estiverem vazias. Os arquivos .dat nunca sao alterados ou removidos.
 */
public final class MigradorDadosMySQL {
    private MigradorDadosMySQL() { }

    public static void main(String[] args) {
        String pastaDados = args.length > 1 ? args[1] : "data";
        boolean executar = args.length > 0 && "--executar".equalsIgnoreCase(args[0]);
        try {
            Dados dados = carregarEValidar(pastaDados);
            System.out.println("PRE-VALIDACAO CONCLUIDA");
            System.out.println("Clientes: " + dados.clientes.size());
            System.out.println("Veiculos: " + dados.veiculos.size());
            System.out.println("Contratos: " + dados.contratos.size());
            System.out.println("Arquivos de origem preservados em: " + pastaDados);
            if (!executar) {
                System.out.println("Modo simulacao: nenhum dado foi enviado ao MySQL.");
                System.out.println("Revise os totais e execute novamente com --executar para importar.");
                return;
            }
            importar(dados);
            System.out.println("IMPORTACAO CONCLUIDA COM SUCESSO.");
        } catch (Exception e) {
            System.err.println("MIGRACAO NAO CONCLUIDA: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }

    private static Dados carregarEValidar(String pastaDados) {
        PersistenciaService persistencia = new PersistenciaService(pastaDados);
        List<Cliente> clientes = persistencia.carregarClientes();
        List<Veiculo> veiculos = persistencia.carregarVeiculos();
        List<Contrato> contratos = persistencia.carregarContratos();
        validar(clientes, veiculos, contratos);
        return new Dados(clientes, veiculos, contratos);
    }

    /** Validacao separada da conexao para permitir teste local da pre-migracao. */
    public static void validar(List<Cliente> clientes, List<Veiculo> veiculos, List<Contrato> contratos) {
        Map<String, Cliente> clientesPorCpf = new HashMap<>();
        Map<String, Veiculo> veiculosPorPlaca = new HashMap<>();
        Set<String> idsContratos = new HashSet<>();
        Map<String, Integer> contratosAtivosPorPlaca = new HashMap<>();

        for (Cliente cliente : clientes) {
            if (cliente == null || clientesPorCpf.put(cliente.getCpf(), cliente) != null)
                throw new IllegalStateException("Existe cliente nulo ou CPF duplicado nos arquivos.");
        }
        for (Veiculo veiculo : veiculos) {
            if (veiculo == null || veiculosPorPlaca.put(veiculo.getPlaca(), veiculo) != null)
                throw new IllegalStateException("Existe veiculo nulo ou placa duplicada nos arquivos.");
        }
        for (Contrato contrato : contratos) {
            if (contrato == null) throw new IllegalStateException("Existe contrato nulo nos arquivos.");
            if (!idsContratos.add(contrato.getId()))
                throw new IllegalStateException("ID de contrato duplicado: " + contrato.getId());
            String cpf = contrato.getCliente().getCpf();
            String placa = contrato.getVeiculo().getPlaca();
            if (!clientesPorCpf.containsKey(cpf))
                throw new IllegalStateException("Contrato " + contrato.getId() + " referencia CPF ausente: " + cpf);
            if (!veiculosPorPlaca.containsKey(placa))
                throw new IllegalStateException("Contrato " + contrato.getId() + " referencia placa ausente: " + placa);
            if (contrato.isAtivo()) {
                int quantidade = contratosAtivosPorPlaca.merge(placa, 1, Integer::sum);
                if (quantidade > 1)
                    throw new IllegalStateException("Mais de um contrato ativo para o veiculo " + placa);
                if (contrato.getDataDevolucao() != null)
                    throw new IllegalStateException("Contrato ativo possui data de devolucao: " + contrato.getId());
            } else if (contrato.getDataDevolucao() == null) {
                throw new IllegalStateException("Contrato fechado sem data de devolucao: " + contrato.getId());
            }
        }
        for (Veiculo veiculo : veiculos) {
            boolean possuiContratoAtivo = contratosAtivosPorPlaca.containsKey(veiculo.getPlaca());
            if (possuiContratoAtivo && veiculo.getStatus() == StatusVeiculo.MANUTENCAO)
                throw new IllegalStateException("Veiculo em manutencao possui contrato ativo: " + veiculo.getPlaca());
            if (!possuiContratoAtivo && veiculo.getStatus() == StatusVeiculo.OCUPADO)
                throw new IllegalStateException("Veiculo marcado como ocupado sem contrato ativo: " + veiculo.getPlaca());
        }
    }

    private static void importar(Dados dados) throws SQLException {
        try (Connection con = ConexaoMySQL.conectar()) {
            con.setAutoCommit(false);
            try {
                exigirTabelasVazias(con);
                inserirClientes(con, dados.clientes);
                inserirVeiculos(con, dados.veiculos, dados.contratos);
                inserirContratos(con, dados.contratos);
                con.commit();
            } catch (SQLException | RuntimeException erro) {
                try { con.rollback(); } catch (SQLException rollback) { erro.addSuppressed(rollback); }
                throw erro;
            } finally {
                try { con.setAutoCommit(true); } catch (SQLException ignorado) { }
            }
        }
    }

    private static void exigirTabelasVazias(Connection con) throws SQLException {
        String[] tabelas = {"clientes", "veiculos", "contratos"};
        for (String tabela : tabelas) {
            try (PreparedStatement ps = con.prepareStatement("SELECT COUNT(*) FROM " + tabela);
                 ResultSet rs = ps.executeQuery()) {
                rs.next();
                if (rs.getLong(1) != 0)
                    throw new SQLException("A tabela " + tabela + " nao esta vazia. Importacao cancelada para evitar duplicidade. "
                            + "Nao apague dados automaticamente; faca uma copia e avalie a conciliacao manual.");
            }
        }
    }

    private static void inserirClientes(Connection con, List<Cliente> clientes) throws SQLException {
        String sql = "INSERT INTO clientes (cpf,nome,telefone,email,idade) VALUES (?,?,?,?,?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            for (Cliente c : clientes) {
                ps.setString(1, c.getCpf()); ps.setString(2, c.getNome());
                ps.setString(3, c.getTelefone()); ps.setString(4, c.getEmail()); ps.setInt(5, c.getIdade());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static void inserirVeiculos(Connection con, List<Veiculo> veiculos, List<Contrato> contratos) throws SQLException {
        Set<String> ocupados = new HashSet<>();
        for (Contrato c : contratos) if (c.isAtivo()) ocupados.add(c.getVeiculo().getPlaca());
        String sql = "INSERT INTO veiculos (placa,categoria,marca,modelo,ano,quilometragem,status) VALUES (?,?,?,?,?,?,?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            for (Veiculo v : veiculos) {
                ps.setString(1, v.getPlaca()); ps.setString(2, v.getCategoria());
                ps.setString(3, v.getMarca()); ps.setString(4, v.getModelo()); ps.setInt(5, v.getAno());
                ps.setBigDecimal(6, BigDecimal.valueOf(v.getQuilometragem()));
                ps.setString(7, ocupados.contains(v.getPlaca()) ? StatusVeiculo.OCUPADO.name() : v.getStatus().name());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static void inserirContratos(Connection con, List<Contrato> contratos) throws SQLException {
        String sql = "INSERT INTO contratos (id,cpf_cliente,placa_veiculo,data_inicio,data_fim_prevista,data_devolucao,"
                + "valor_diarias,valor_seguro,valor_manutencao,valor_total,ativo) VALUES (?,?,?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            for (Contrato c : contratos) {
                ps.setString(1, c.getId()); ps.setString(2, c.getCliente().getCpf());
                ps.setString(3, c.getVeiculo().getPlaca()); ps.setDate(4, java.sql.Date.valueOf(c.getDataInicio()));
                ps.setDate(5, java.sql.Date.valueOf(c.getDataFimPrevista()));
                if (c.getDataDevolucao() == null) ps.setNull(6, java.sql.Types.DATE);
                else ps.setDate(6, java.sql.Date.valueOf(c.getDataDevolucao()));
                ps.setBigDecimal(7, BigDecimal.valueOf(c.getValorDiarias()));
                ps.setBigDecimal(8, BigDecimal.valueOf(c.getValorSeguro()));
                ps.setBigDecimal(9, BigDecimal.valueOf(c.getValorManutencao()));
                ps.setBigDecimal(10, BigDecimal.valueOf(c.getValorTotal())); ps.setBoolean(11, c.isAtivo());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static final class Dados {
        final List<Cliente> clientes; final List<Veiculo> veiculos; final List<Contrato> contratos;
        Dados(List<Cliente> clientes, List<Veiculo> veiculos, List<Contrato> contratos) {
            this.clientes = new ArrayList<>(clientes); this.veiculos = new ArrayList<>(veiculos);
            this.contratos = new ArrayList<>(contratos);
        }
    }
}
