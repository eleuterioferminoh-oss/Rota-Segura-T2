package com.rotasegura.gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.List;
import java.util.Locale;
import java.text.Normalizer;
import java.util.stream.Collectors;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import com.rotasegura.exception.VeiculoIndisponivelException;
import com.rotasegura.exception.VeiculoInvalidoException;
import com.rotasegura.model.*;
import com.rotasegura.service.LocadoraService;

public class TelaVeiculos extends JInternalFrame {
    private static final long serialVersionUID = 1L;
    private final LocadoraService service;
    private JTextField txtPlaca, txtMarca, txtModelo, txtAno, txtKm, txtPesquisa;
    private JComboBox<String> cbCategoria;
    private JTable tabela;
    private VeiculoTableModel modeloTabela;
    private String placaOriginal;

    public TelaVeiculos(LocadoraService service) {
        super("Gerenciamento de Veiculos", true, true, true, true);
        this.service = service;
        setSize(1000, 590); setLayout(new BorderLayout());
        JPanel principal = new JPanel(new BorderLayout(10, 10));
        principal.setBorder(new EmptyBorder(12, 12, 12, 12));
        principal.add(criarFormulario(), BorderLayout.NORTH);
        principal.add(criarTabela(), BorderLayout.CENTER);
        principal.add(criarBotoes(), BorderLayout.SOUTH);
        add(principal); atualizarTabela();
    }

    private JPanel criarFormulario() {
        JPanel p = new JPanel(new GridLayout(2, 6, 8, 6));
        p.setBorder(new TitledBorder("Dados do Veiculo"));
        cbCategoria = new JComboBox<>(new String[]{"Popular", "Sedan", "SUV"});
        txtPlaca = new JTextField(); txtMarca = new JTextField(); txtModelo = new JTextField();
        txtAno = new JTextField(); txtKm = new JTextField();
        p.add(new JLabel("Categoria:")); p.add(new JLabel("Placa:"));
        p.add(new JLabel("Marca:")); p.add(new JLabel("Modelo:"));
        p.add(new JLabel("Ano:")); p.add(new JLabel("Quilometragem:"));
        p.add(cbCategoria); p.add(txtPlaca); p.add(txtMarca);
        p.add(txtModelo); p.add(txtAno); p.add(txtKm);
        return p;
    }

    private JPanel criarTabela() {
        JPanel p = new JPanel(new BorderLayout(5, 5));
        modeloTabela = new VeiculoTableModel(); tabela = new JTable(modeloTabela);
        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabela.setRowHeight(26);
        tabela.setAutoCreateRowSorter(true);
        tabela.setFillsViewportHeight(true);
        tabela.getTableHeader().setReorderingAllowed(false);
        tabela.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) carregarSelecionado();
        });
        p.add(new JScrollPane(tabela), BorderLayout.CENTER);
        JPanel busca = new JPanel(new BorderLayout(5, 5)); txtPesquisa = new JTextField();
        JButton pesquisar = new JButton("Pesquisar"); JButton todos = new JButton("Mostrar todos");
        pesquisar.addActionListener(e -> pesquisar());
        txtPesquisa.addActionListener(e -> pesquisar());
        todos.addActionListener(e -> {
            txtPesquisa.setText("");
            atualizarTabela();
        });
        busca.add(new JLabel("Placa, marca ou modelo:"), BorderLayout.WEST);
        busca.add(txtPesquisa, BorderLayout.CENTER);
        JPanel a = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0)); a.add(pesquisar); a.add(todos);
        busca.add(a, BorderLayout.EAST); p.add(busca, BorderLayout.NORTH);
        return p;
    }

    private JPanel criarBotoes() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton cadastrar = new JButton("Cadastrar"); JButton editar = new JButton("Editar");
        JButton excluir = new JButton("Excluir"); JButton manutencao = new JButton("Enviar para manutencao");
        JButton liberar = new JButton("Liberar manutencao"); JButton limpar = new JButton("Limpar");
        cadastrar.addActionListener(e -> cadastrar()); editar.addActionListener(e -> editar());
        excluir.addActionListener(e -> excluir()); manutencao.addActionListener(e -> colocarEmManutencao());
        liberar.addActionListener(e -> liberarManutencao()); limpar.addActionListener(e -> limparCampos());
        p.add(cadastrar); p.add(editar); p.add(excluir); p.add(manutencao); p.add(liberar); p.add(limpar);
        return p;
    }

    private Veiculo criarVeiculo() throws VeiculoInvalidoException {
        String placa = txtPlaca.getText().trim(), marca = txtMarca.getText().trim();
        String modelo = txtModelo.getText().trim();
        int ano = Integer.parseInt(txtAno.getText().trim());
        double km = Double.parseDouble(txtKm.getText().trim().replace(',', '.'));
        switch (cbCategoria.getSelectedItem().toString()) {
            case "Popular": return new Popular(placa, marca, modelo, ano, km);
            case "Sedan": return new Sedan(placa, marca, modelo, ano, km);
            case "SUV": return new SUV(placa, marca, modelo, ano, km);
            default: throw new VeiculoInvalidoException("Categoria invalida.");
        }
    }

    private void cadastrar() {
        try {
            service.cadastrarVeiculo(criarVeiculo());
            JOptionPane.showMessageDialog(this, "Veiculo cadastrado com sucesso.");
            atualizarTabela(); limparCampos();
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Ano e quilometragem devem ser numeros.");
        } catch (VeiculoInvalidoException e) { JOptionPane.showMessageDialog(this, e.getMessage()); }
        catch (IllegalStateException e) { JOptionPane.showMessageDialog(this, e.getMessage(), "Erro ao salvar", JOptionPane.ERROR_MESSAGE); }
    }

    private void editar() {
        if (placaOriginal == null) { JOptionPane.showMessageDialog(this, "Selecione um veiculo."); return; }
        try {
            service.editarVeiculo(placaOriginal, criarVeiculo());
            JOptionPane.showMessageDialog(this, "Veiculo atualizado com sucesso.");
            atualizarTabela(); limparCampos();
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Ano e quilometragem devem ser numeros.");
        } catch (VeiculoInvalidoException e) { JOptionPane.showMessageDialog(this, e.getMessage()); }
        catch (IllegalStateException e) { JOptionPane.showMessageDialog(this, e.getMessage(), "Erro ao salvar", JOptionPane.ERROR_MESSAGE); }
    }

    private void excluir() {
        if (placaOriginal == null) { JOptionPane.showMessageDialog(this, "Selecione um veiculo."); return; }
        int opcao = JOptionPane.showConfirmDialog(this, "Deseja excluir o veiculo selecionado?",
                "Confirmar exclusao", JOptionPane.YES_NO_OPTION);
        if (opcao != JOptionPane.YES_OPTION) return;
        try {
            service.excluirVeiculo(placaOriginal);
            JOptionPane.showMessageDialog(this, "Veiculo excluido com sucesso.");
            atualizarTabela(); limparCampos();
        } catch (VeiculoInvalidoException e) { JOptionPane.showMessageDialog(this, e.getMessage()); }
        catch (IllegalStateException e) { JOptionPane.showMessageDialog(this, e.getMessage(), "Erro ao salvar", JOptionPane.ERROR_MESSAGE); }
    }

    private void carregarSelecionado() {
        int linha = tabela.getSelectedRow(); if (linha < 0) return;
        Veiculo v = modeloTabela.getVeiculo(tabela.convertRowIndexToModel(linha));
        placaOriginal = v.getPlaca(); cbCategoria.setSelectedItem(v.getCategoria()); cbCategoria.setEnabled(false);
        txtPlaca.setText(v.getPlaca()); txtMarca.setText(v.getMarca()); txtModelo.setText(v.getModelo());
        txtAno.setText(String.valueOf(v.getAno())); txtKm.setText(String.valueOf(v.getQuilometragem()));
    }

    private void pesquisar() {
        String busca = normalizar(txtPesquisa.getText());
        List<Veiculo> filtrados = service.listarVeiculos().stream()
                .filter(v -> normalizar(v.getPlaca()).contains(busca)
                        || normalizar(v.getMarca()).contains(busca)
                        || normalizar(v.getModelo()).contains(busca))
                .collect(Collectors.toList());
        modeloTabela.atualizarTabela(filtrados);
        limparSelecao();
    }

    private String normalizar(String texto) {
        String semAcentos = Normalizer.normalize(texto == null ? "" : texto,
                Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return semAcentos.toLowerCase(Locale.ROOT).trim();
    }

    private void colocarEmManutencao() {
        if (placaOriginal == null) { JOptionPane.showMessageDialog(this, "Selecione um veiculo."); return; }
        try { service.colocarEmManutencao(placaOriginal); JOptionPane.showMessageDialog(this, "Veiculo enviado para manutencao.");
            atualizarTabela(); limparCampos();
        } catch (VeiculoIndisponivelException e) { JOptionPane.showMessageDialog(this, e.getMessage()); }
        catch (IllegalStateException e) { JOptionPane.showMessageDialog(this, e.getMessage(), "Erro ao salvar", JOptionPane.ERROR_MESSAGE); }
    }

    private void liberarManutencao() {
        if (placaOriginal == null) { JOptionPane.showMessageDialog(this, "Selecione um veiculo."); return; }
        try { service.liberarDeManutencao(placaOriginal); JOptionPane.showMessageDialog(this, "Veiculo liberado.");
            atualizarTabela(); limparCampos();
        } catch (VeiculoIndisponivelException e) { JOptionPane.showMessageDialog(this, e.getMessage()); }
        catch (IllegalStateException e) { JOptionPane.showMessageDialog(this, e.getMessage(), "Erro ao salvar", JOptionPane.ERROR_MESSAGE); }
    }

    private void atualizarTabela() {
        modeloTabela.atualizarTabela(service.listarVeiculos());
        limparSelecao();
    }

    private void limparSelecao() {
        placaOriginal = null;
        tabela.clearSelection();
        cbCategoria.setEnabled(true);
        cbCategoria.setSelectedIndex(0);
        txtPlaca.setText(""); txtMarca.setText(""); txtModelo.setText("");
        txtAno.setText(""); txtKm.setText("");
    }

    private void limparCampos() { limparSelecao(); }
}
