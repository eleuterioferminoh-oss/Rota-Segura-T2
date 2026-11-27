package com.rotasegura.gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.time.format.DateTimeParseException;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import com.rotasegura.exception.ClienteInvalidoException;
import com.rotasegura.exception.DataInvalidaException;
import com.rotasegura.exception.VeiculoIndisponivelException;
import com.rotasegura.model.Cliente;
import com.rotasegura.model.Contrato;
import com.rotasegura.model.Veiculo;
import com.rotasegura.service.LocadoraService;

public class TelaLocacoes extends JInternalFrame {
    private static final long serialVersionUID = 1L;
    private final LocadoraService service;
    private JComboBox<Cliente> cbClientes;
    private JComboBox<Veiculo> cbVeiculos;
    private JTextField txtDataInicio, txtDataFim;
    private JTable tabela;
    private ContratoTableModel modeloTabela;
    private final DateTimeFormatter formato = DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    public TelaLocacoes(LocadoraService service) {
        super("Gerenciamento de Locacoes", true, true, true, true);
        this.service = service; setSize(1100, 600); setLayout(new BorderLayout());
        JPanel principal = new JPanel(new BorderLayout(10, 10));
        principal.setBorder(new EmptyBorder(12, 12, 12, 12));
        principal.add(criarFormulario(), BorderLayout.NORTH);
        principal.add(criarTabela(), BorderLayout.CENTER);
        principal.add(criarBotoes(), BorderLayout.SOUTH);
        add(principal); atualizarDados();
    }

    private JPanel criarFormulario() {
        JPanel p = new JPanel(new GridLayout(2, 4, 8, 6)); p.setBorder(new TitledBorder("Nova Locacao"));
        cbClientes = new JComboBox<>(); cbVeiculos = new JComboBox<>();
        txtDataInicio = new JTextField(LocalDate.now().format(formato));
        txtDataFim = new JTextField(LocalDate.now().plusDays(1).format(formato));
        p.add(new JLabel("Cliente:")); p.add(cbClientes); p.add(new JLabel("Veiculo disponivel:")); p.add(cbVeiculos);
        p.add(new JLabel("Data de inicio (DD/MM/AAAA):")); p.add(txtDataInicio);
        p.add(new JLabel("Devolucao prevista (DD/MM/AAAA):")); p.add(txtDataFim);
        cbClientes.setRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;
            @Override public java.awt.Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, focus);
                if (value instanceof Cliente) { Cliente c=(Cliente)value; setText(c.getNome()+" - "+c.getCpf()); }
                return this;
            }
        });
        cbVeiculos.setRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;
            @Override public java.awt.Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, focus);
                if (value instanceof Veiculo) { Veiculo v=(Veiculo)value; setText(v.getCategoria()+" - "+v.getMarca()+" "+v.getModelo()+" - "+v.getPlaca()); }
                return this;
            }
        });
        return p;
    }

    private JPanel criarTabela() {
        JPanel p = new JPanel(new BorderLayout()); modeloTabela = new ContratoTableModel(); tabela = new JTable(modeloTabela);
        tabela.setRowHeight(24); p.add(new JScrollPane(tabela), BorderLayout.CENTER); return p;
    }

    private JPanel criarBotoes() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.RIGHT)); JButton registrar = new JButton("Registrar locacao");
        JButton atualizar = new JButton("Atualizar dados"); registrar.addActionListener(e -> cadastrarLocacao());
        atualizar.addActionListener(e -> atualizarDados()); p.add(registrar); p.add(atualizar); return p;
    }

    private void cadastrarLocacao() {
        Cliente cliente = (Cliente) cbClientes.getSelectedItem(); Veiculo veiculo = (Veiculo) cbVeiculos.getSelectedItem();
        if (cliente == null) { JOptionPane.showMessageDialog(this, "Cadastre ou selecione um cliente."); return; }
        if (veiculo == null) { JOptionPane.showMessageDialog(this, "Nao existem veiculos disponiveis."); return; }
        try {
            LocalDate inicio = LocalDate.parse(txtDataInicio.getText().trim(), formato);
            LocalDate fim = LocalDate.parse(txtDataFim.getText().trim(), formato);
            Contrato contrato = service.abrirLocacao(cliente.getCpf(), veiculo.getPlaca(), inicio, fim);
            JOptionPane.showMessageDialog(this, "Locacao registrada. Codigo: " + contrato.getId()
                    + "\nValor previsto: R$ " + String.format("%.2f", contrato.getValorTotal()));
            atualizarDados();
        } catch (DateTimeParseException e) {
            JOptionPane.showMessageDialog(this, "Informe as datas no formato DD/MM/AAAA.");
        } catch (ClienteInvalidoException | VeiculoIndisponivelException | DataInvalidaException e) {
            JOptionPane.showMessageDialog(this, e.getMessage());
        } catch (IllegalStateException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Erro ao salvar", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void atualizarDados() {
        cbClientes.removeAllItems(); for (Cliente c : service.listarClientes()) cbClientes.addItem(c);
        cbVeiculos.removeAllItems(); for (Veiculo v : service.listarVeiculosDisponiveis()) cbVeiculos.addItem(v);
        modeloTabela.atualizarTabela(service.listarContratos());
    }
}
