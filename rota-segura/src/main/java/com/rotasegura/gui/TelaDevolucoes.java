package com.rotasegura.gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.time.format.DateTimeParseException;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import com.rotasegura.exception.DataInvalidaException;
import com.rotasegura.exception.VeiculoIndisponivelException;
import com.rotasegura.model.Contrato;
import com.rotasegura.service.LocadoraService;

public class TelaDevolucoes extends JInternalFrame {
    private static final long serialVersionUID = 1L;
    private final LocadoraService service;
    private JTable tabela;
    private ContratoTableModel modeloTabela;
    private JTextField txtDataDevolucao;
    private Contrato contratoSelecionado;
    private final DateTimeFormatter formato = DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    public TelaDevolucoes(LocadoraService service) {
        super("Devolucoes de Veiculos", true, true, true, true);
        this.service = service; setSize(1100, 590); setLayout(new BorderLayout());
        JPanel principal = new JPanel(new BorderLayout(10, 10)); principal.setBorder(new EmptyBorder(12,12,12,12));
        principal.add(criarTabela(), BorderLayout.CENTER); principal.add(criarPainelInferior(), BorderLayout.SOUTH);
        add(principal); atualizarTabela();
    }

    private JPanel criarTabela() {
        JPanel p = new JPanel(new BorderLayout()); p.setBorder(new TitledBorder("Locacoes em andamento"));
        modeloTabela = new ContratoTableModel(); tabela = new JTable(modeloTabela); tabela.setRowHeight(24);
        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabela.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int linha=tabela.getSelectedRow();
                contratoSelecionado = linha < 0 ? null : modeloTabela.getContrato(tabela.convertRowIndexToModel(linha));
            }
        });
        p.add(new JScrollPane(tabela), BorderLayout.CENTER); return p;
    }

    private JPanel criarPainelInferior() {
        JPanel p = new JPanel(new BorderLayout(8,8)); JPanel dados = new JPanel(new FlowLayout(FlowLayout.LEFT));
        dados.setBorder(new TitledBorder("Dados da devolucao")); txtDataDevolucao = new JTextField(LocalDate.now().format(formato), 12);
        dados.add(new JLabel("Data (DD/MM/AAAA):")); dados.add(txtDataDevolucao);
        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT)); JButton finalizar = new JButton("Finalizar devolucao");
        JButton comprovante = new JButton("Ver comprovante"); JButton atualizar = new JButton("Atualizar");
        finalizar.addActionListener(e -> finalizarDevolucao()); comprovante.addActionListener(e -> visualizarComprovante());
        atualizar.addActionListener(e -> atualizarTabela()); botoes.add(finalizar); botoes.add(comprovante); botoes.add(atualizar);
        p.add(dados, BorderLayout.WEST); p.add(botoes, BorderLayout.EAST); return p;
    }

    private void finalizarDevolucao() {
        if (contratoSelecionado == null) { JOptionPane.showMessageDialog(this, "Selecione uma locacao."); return; }
        try {
            LocalDate data = LocalDate.parse(txtDataDevolucao.getText().trim(), formato);
            int opcao = JOptionPane.showConfirmDialog(this, "Finalizar contrato " + contratoSelecionado.getId() + "?",
                    "Confirmar devolucao", JOptionPane.YES_NO_OPTION);
            if (opcao != JOptionPane.YES_OPTION) return;
            Contrato fechado = service.devolverVeiculo(contratoSelecionado.getId(), data);
            String mensagem = "Devolucao finalizada.\nValor final: R$ "
                    + String.format("%.2f", fechado.getValorTotal());
            try {
                service.exportarComprovante(fechado);
            } catch (IllegalStateException erroComprovante) {
                // O contrato ja foi salvo e fechado. A falha do TXT nao desfaz a devolucao.
                mensagem += "\n\nAtencao: a devolucao foi salva, mas nao foi possivel exportar "
                        + "o comprovante em arquivo.\n" + erroComprovante.getMessage();
            }
            JOptionPane.showMessageDialog(this, mensagem);
            mostrarDocumento(fechado); atualizarTabela();
        } catch (DateTimeParseException e) {
            JOptionPane.showMessageDialog(this, "Data invalida. Utilize DD/MM/AAAA.");
        } catch (DataInvalidaException | VeiculoIndisponivelException e) {
            JOptionPane.showMessageDialog(this, e.getMessage());
        } catch (IllegalStateException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Erro ao salvar", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void visualizarComprovante() {
        if (contratoSelecionado == null) { JOptionPane.showMessageDialog(this, "Selecione uma locacao."); return; }
        mostrarDocumento(contratoSelecionado);
    }

    private void mostrarDocumento(Contrato contrato) {
        JTextArea area = new JTextArea(contrato.gerarDocumento()); area.setEditable(false);
        area.setFont(new java.awt.Font("Monospaced", java.awt.Font.PLAIN, 12));
        JScrollPane scroll = new JScrollPane(area); scroll.setPreferredSize(new java.awt.Dimension(620, 440));
        JOptionPane.showMessageDialog(this, scroll, "Comprovante - " + contrato.getId(), JOptionPane.INFORMATION_MESSAGE);
    }

    private void atualizarTabela() {
        modeloTabela.atualizarTabela(service.listarContratosAtivos()); contratoSelecionado = null; tabela.clearSelection();
    }
}
