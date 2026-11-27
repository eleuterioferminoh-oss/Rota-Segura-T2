package com.rotasegura.gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.io.IOException;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import com.rotasegura.service.LocadoraService;

public class TelaRelatorios extends JInternalFrame {
    private static final long serialVersionUID = 1L;
    private final LocadoraService service;
    private JTextArea areaRelatorio;

    public TelaRelatorios(LocadoraService service) {
        super("Relatorios do Sistema", true, true, true, true);
        this.service=service; setSize(900,600); setLayout(new BorderLayout());
        JPanel principal=new JPanel(new BorderLayout(10,10)); principal.setBorder(new EmptyBorder(15,15,15,15));
        principal.add(criarCabecalho(),BorderLayout.NORTH); principal.add(criarArea(),BorderLayout.CENTER);
        principal.add(criarBotoes(),BorderLayout.SOUTH); add(principal); atualizarRelatorio();
    }
    private JPanel criarCabecalho() {
        JPanel p=new JPanel(new BorderLayout(4,4)); JLabel titulo=new JLabel("RELATORIO DE FECHAMENTO");
        titulo.setFont(new Font("Arial",Font.BOLD,22)); JLabel subtitulo=new JLabel("Resumo geral da Locadora Rota Segura");
        p.add(titulo,BorderLayout.NORTH); p.add(subtitulo,BorderLayout.SOUTH); return p;
    }
    private JPanel criarArea() {
        JPanel p=new JPanel(new BorderLayout()); p.setBorder(new TitledBorder("Informacoes da locadora"));
        areaRelatorio=new JTextArea(); areaRelatorio.setEditable(false); areaRelatorio.setFont(new Font("Monospaced",Font.PLAIN,14));
        p.add(new JScrollPane(areaRelatorio),BorderLayout.CENTER); return p;
    }
    private JPanel criarBotoes() {
        JPanel p=new JPanel(new FlowLayout(FlowLayout.RIGHT)); JButton atualizar=new JButton("Atualizar relatorio");
        JButton exportar=new JButton("Exportar TXT"); atualizar.addActionListener(e->atualizarRelatorio());
        exportar.addActionListener(e->exportarRelatorio()); p.add(atualizar); p.add(exportar); return p;
    }
    private void atualizarRelatorio() { areaRelatorio.setText(service.gerarRelatorioFechamento()); areaRelatorio.setCaretPosition(0); }
    private void exportarRelatorio() {
        try { service.exportarRelatorioFechamento(); JOptionPane.showMessageDialog(this,"Relatorio salvo em data/relatorio_fechamento.txt"); }
        catch(IOException e) { JOptionPane.showMessageDialog(this,"Erro ao exportar: "+e.getMessage(),"Erro",JOptionPane.ERROR_MESSAGE); }
    }
}
