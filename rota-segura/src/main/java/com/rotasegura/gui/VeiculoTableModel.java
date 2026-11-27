package com.rotasegura.gui;

import java.util.ArrayList;
import java.util.List;
import javax.swing.table.AbstractTableModel;
import com.rotasegura.model.Veiculo;

public class VeiculoTableModel extends AbstractTableModel {
    private static final long serialVersionUID = 1L;
    private final String[] colunas = {"Placa", "Categoria", "Marca", "Modelo", "Ano", "Km", "Status", "Diaria"};
    private List<Veiculo> veiculos = new ArrayList<>();
    @Override public int getRowCount() { return veiculos.size(); }
    @Override public int getColumnCount() { return colunas.length; }
    @Override public String getColumnName(int coluna) { return colunas[coluna]; }
    @Override public Object getValueAt(int linha, int coluna) {
        Veiculo v = veiculos.get(linha);
        switch (coluna) {
            case 0: return v.getPlaca();
            case 1: return v.getCategoria();
            case 2: return v.getMarca();
            case 3: return v.getModelo();
            case 4: return v.getAno();
            case 5: return v.getQuilometragem();
            case 6: return v.getStatus().getDescricao();
            case 7: return String.format("R$ %.2f", v.calcularDiaria());
            default: return null;
        }
    }
    public Veiculo getVeiculo(int linha) { return veiculos.get(linha); }
    public void atualizarTabela(List<Veiculo> lista) {
        veiculos = new ArrayList<>(lista); fireTableDataChanged();
    }
}
