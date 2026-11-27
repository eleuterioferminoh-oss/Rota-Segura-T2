package com.rotasegura.gui;

import java.util.ArrayList;
import java.util.List;
import javax.swing.table.AbstractTableModel;
import com.rotasegura.model.Cliente;

public class ClienteTableModel extends AbstractTableModel {
    private static final long serialVersionUID = 1L;
    private final String[] colunas = {"CPF", "Nome", "Telefone", "E-mail", "Idade"};
    private List<Cliente> clientes = new ArrayList<>();

    @Override public int getRowCount() { return clientes.size(); }
    @Override public int getColumnCount() { return colunas.length; }
    @Override public String getColumnName(int coluna) { return colunas[coluna]; }

    @Override
    public Object getValueAt(int linha, int coluna) {
        Cliente cliente = clientes.get(linha);
        switch (coluna) {
            case 0: return cliente.getCpf();
            case 1: return cliente.getNome();
            case 2: return cliente.getTelefone();
            case 3: return cliente.getEmail();
            case 4: return cliente.getIdade();
            default: return null;
        }
    }

    public Cliente getCliente(int linha) { return clientes.get(linha); }
    public void atualizarTabela(List<Cliente> lista) {
        clientes = new ArrayList<>(lista);
        fireTableDataChanged();
    }
}
