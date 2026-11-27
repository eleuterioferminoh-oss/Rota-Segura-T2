package com.rotasegura.gui;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.table.AbstractTableModel;
import com.rotasegura.model.Contrato;

public class ContratoTableModel extends AbstractTableModel {
    private static final long serialVersionUID = 1L;
    private final String[] colunas = {"Codigo", "Cliente", "CPF", "Veiculo", "Inicio", "Devolucao prevista", "Dias", "Valor", "Situacao"};
    private final DateTimeFormatter formato = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private List<Contrato> contratos = new ArrayList<>();
    @Override public int getRowCount() { return contratos.size(); }
    @Override public int getColumnCount() { return colunas.length; }
    @Override public String getColumnName(int coluna) { return colunas[coluna]; }
    @Override public Object getValueAt(int linha, int coluna) {
        Contrato c = contratos.get(linha);
        switch (coluna) {
            case 0: return c.getId();
            case 1: return c.getCliente().getNome();
            case 2: return c.getCliente().getCpf();
            case 3: return c.getVeiculo().getPlaca();
            case 4: return c.getDataInicio().format(formato);
            case 5: return c.getDataFimPrevista().format(formato);
            case 6: return c.getDiasLocados();
            case 7: return String.format("R$ %.2f", c.getValorTotal());
            case 8: return c.isAtivo() ? "Ativo" : "Fechado";
            default: return null;
        }
    }
    public Contrato getContrato(int linha) { return contratos.get(linha); }
    public void atualizarTabela(List<Contrato> lista) { contratos = new ArrayList<>(lista); fireTableDataChanged(); }
}
