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
import com.rotasegura.exception.ClienteInvalidoException;
import com.rotasegura.model.Cliente;
import com.rotasegura.service.LocadoraService;

public class TelaClientes extends JInternalFrame {
    private static final long serialVersionUID = 1L;
    private final LocadoraService service;
    private JTextField txtCpf, txtNome, txtTelefone, txtEmail, txtIdade, txtPesquisa;
    private JTable tabela;
    private ClienteTableModel modeloTabela;
    private String cpfOriginal;

    public TelaClientes(LocadoraService service) {
        super("Gerenciamento de Clientes", true, true, true, true);
        this.service = service;
        setSize(900, 570);
        setLayout(new BorderLayout());
        JPanel principal = new JPanel(new BorderLayout(10, 10));
        principal.setBorder(new EmptyBorder(12, 12, 12, 12));
        principal.add(criarFormulario(), BorderLayout.NORTH);
        principal.add(criarTabela(), BorderLayout.CENTER);
        principal.add(criarBotoes(), BorderLayout.SOUTH);
        add(principal);
        atualizarTabela();
    }

    private JPanel criarFormulario() {
        JPanel painel = new JPanel(new GridLayout(2, 5, 8, 6));
        painel.setBorder(new TitledBorder("Dados do Cliente"));
        txtCpf = new JTextField(); txtNome = new JTextField();
        txtTelefone = new JTextField(); txtEmail = new JTextField(); txtIdade = new JTextField();
        painel.add(new JLabel("CPF:")); painel.add(new JLabel("Nome:"));
        painel.add(new JLabel("Telefone:")); painel.add(new JLabel("E-mail:"));
        painel.add(new JLabel("Idade:"));
        txtCpf.setToolTipText("Informe os 11 dígitos do CPF.");
        txtTelefone.setToolTipText("Informe o telefone com DDD.");
        txtEmail.setToolTipText("Informe um endereço de e-mail válido.");
        painel.add(txtCpf); painel.add(txtNome); painel.add(txtTelefone);
        painel.add(txtEmail); painel.add(txtIdade);
        return painel;
    }

    private JPanel criarTabela() {
        JPanel painel = new JPanel(new BorderLayout(5, 5));
        modeloTabela = new ClienteTableModel();
        tabela = new JTable(modeloTabela);
        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabela.setRowHeight(26);
        tabela.setAutoCreateRowSorter(true);
        tabela.setFillsViewportHeight(true);
        tabela.getTableHeader().setReorderingAllowed(false);
        tabela.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) carregarSelecionado();
        });
        painel.add(new JScrollPane(tabela), BorderLayout.CENTER);
        JPanel pesquisa = new JPanel(new BorderLayout(5, 5));
        txtPesquisa = new JTextField();
        JButton btnPesquisar = new JButton("Pesquisar");
        JButton btnTodos = new JButton("Mostrar todos");
        btnPesquisar.addActionListener(e -> pesquisar());
        txtPesquisa.addActionListener(e -> pesquisar());
        btnTodos.addActionListener(e -> {
            txtPesquisa.setText("");
            atualizarTabela();
        });
        pesquisa.add(new JLabel("Pesquisar CPF ou nome:"), BorderLayout.WEST);
        pesquisa.add(txtPesquisa, BorderLayout.CENTER);
        JPanel acoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        acoes.add(btnPesquisar); acoes.add(btnTodos);
        pesquisa.add(acoes, BorderLayout.EAST);
        painel.add(pesquisa, BorderLayout.NORTH);
        return painel;
    }

    private JPanel criarBotoes() {
        JPanel painel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton cadastrar = new JButton("Cadastrar");
        JButton editar = new JButton("Editar");
        JButton excluir = new JButton("Excluir");
        JButton limpar = new JButton("Limpar");
        cadastrar.addActionListener(e -> cadastrar());
        editar.addActionListener(e -> editar());
        excluir.addActionListener(e -> excluir());
        limpar.addActionListener(e -> limparCampos());
        painel.add(cadastrar); painel.add(editar); painel.add(excluir); painel.add(limpar);
        return painel;
    }

    private Cliente lerFormulario() throws ClienteInvalidoException {
        int idade = Integer.parseInt(txtIdade.getText().trim());
        return new Cliente(txtCpf.getText().trim(), txtNome.getText().trim(),
                txtTelefone.getText().trim(), txtEmail.getText().trim(), idade);
    }

    private void cadastrar() {
        try {
            service.cadastrarCliente(lerFormulario());
            JOptionPane.showMessageDialog(this, "Cliente cadastrado com sucesso.");
            atualizarTabela(); limparCampos();
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "A idade deve ser um numero.");
        } catch (ClienteInvalidoException e) {
            JOptionPane.showMessageDialog(this, e.getMessage());
        } catch (IllegalStateException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Erro ao salvar", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void editar() {
        if (cpfOriginal == null) {
            JOptionPane.showMessageDialog(this, "Selecione um cliente na tabela.");
            return;
        }
        try {
            service.editarCliente(cpfOriginal, lerFormulario());
            JOptionPane.showMessageDialog(this, "Cliente atualizado com sucesso.");
            atualizarTabela(); limparCampos();
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "A idade deve ser um numero.");
        } catch (ClienteInvalidoException e) {
            JOptionPane.showMessageDialog(this, e.getMessage());
        } catch (IllegalStateException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Erro ao salvar", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void excluir() {
        if (cpfOriginal == null) {
            JOptionPane.showMessageDialog(this, "Selecione um cliente na tabela.");
            return;
        }
        int opcao = JOptionPane.showConfirmDialog(this,
                "Deseja excluir o cliente selecionado?", "Confirmar exclusao",
                JOptionPane.YES_NO_OPTION);
        if (opcao != JOptionPane.YES_OPTION) return;
        try {
            service.excluirCliente(cpfOriginal);
            JOptionPane.showMessageDialog(this, "Cliente excluido com sucesso.");
            atualizarTabela(); limparCampos();
        } catch (ClienteInvalidoException e) {
            JOptionPane.showMessageDialog(this, e.getMessage());
        } catch (IllegalStateException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Erro ao salvar", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void carregarSelecionado() {
        int linha = tabela.getSelectedRow();
        if (linha < 0) return;
        Cliente c = modeloTabela.getCliente(tabela.convertRowIndexToModel(linha));
        cpfOriginal = c.getCpf();
        txtCpf.setText(c.getCpf()); txtNome.setText(c.getNome());
        txtTelefone.setText(c.getTelefone()); txtEmail.setText(c.getEmail());
        txtIdade.setText(String.valueOf(c.getIdade()));
    }

    private void pesquisar() {
        String busca = normalizar(txtPesquisa.getText());
        String cpfBusca = txtPesquisa.getText().replaceAll("[^0-9]", "");
        List<Cliente> filtrados = service.listarClientes().stream()
                .filter(c -> normalizar(c.getNome()).contains(busca)
                        || (!cpfBusca.isEmpty()
                            && c.getCpf().replaceAll("[^0-9]", "").contains(cpfBusca)))
                .collect(Collectors.toList());
        modeloTabela.atualizarTabela(filtrados);
        limparSelecao();
    }

    private String normalizar(String texto) {
        String semAcentos = Normalizer.normalize(texto == null ? "" : texto,
                Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return semAcentos.toLowerCase(Locale.ROOT).trim();
    }

    private void atualizarTabela() {
        modeloTabela.atualizarTabela(service.listarClientes());
        limparSelecao();
    }

    private void limparSelecao() {
        cpfOriginal = null;
        tabela.clearSelection();
        txtCpf.setText(""); txtNome.setText(""); txtTelefone.setText("");
        txtEmail.setText(""); txtIdade.setText("");
    }

    private void limparCampos() {
        cpfOriginal = null;
        txtCpf.setText(""); txtNome.setText(""); txtTelefone.setText("");
        txtEmail.setText(""); txtIdade.setText("");
        tabela.clearSelection();
    }
}
