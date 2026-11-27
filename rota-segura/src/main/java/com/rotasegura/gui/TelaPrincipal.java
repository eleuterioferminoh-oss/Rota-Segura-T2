package com.rotasegura.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.beans.PropertyVetoException;
import java.util.HashMap;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import com.rotasegura.service.LocadoraService;

public class TelaPrincipal extends JFrame {
    private static final long serialVersionUID = 1L;
    private final LocadoraService service;
    private JDesktopPane desktopPane;
    private JLabel lblStatus;
    private final Map<String, JInternalFrame> telasAbertas = new HashMap<>();

    public TelaPrincipal(LocadoraService service) {
        super("Rota Segura - Sistema de Locacao");
        this.service=service;
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent evento) {
                try {
                    service.salvarTudo();
                    dispose();
                } catch (IllegalStateException erro) {
                    JOptionPane.showMessageDialog(TelaPrincipal.this, erro.getMessage(),
                            "Erro ao salvar", JOptionPane.ERROR_MESSAGE);
                }
            }
        });
        setMinimumSize(new Dimension(1050,680)); setSize(1200,760); setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        add(criarMenuLateral(),BorderLayout.WEST);
        add(criarAreaPrincipal(),BorderLayout.CENTER);
        add(criarRodape(),BorderLayout.SOUTH);
    }

    private JPanel criarMenuLateral() {
        JPanel menu=new JPanel(new BorderLayout()); menu.setPreferredSize(new Dimension(210,0));
        menu.setBackground(new Color(31,41,55));
        JLabel marca=new JLabel("ROTA SEGURA",SwingConstants.CENTER); marca.setForeground(Color.WHITE);
        marca.setFont(new Font("Arial",Font.BOLD,20)); marca.setBorder(new EmptyBorder(25,8,25,8));
        menu.add(marca,BorderLayout.NORTH);
        JPanel botoes=new JPanel(new GridLayout(0,1,0,8)); botoes.setOpaque(false);
        botoes.setBorder(new EmptyBorder(10,12,10,12));
        adicionarBotao(botoes,"Inicio","Inicio"); adicionarBotao(botoes,"Clientes","Clientes");
        adicionarBotao(botoes,"Veiculos","Veiculos"); adicionarBotao(botoes,"Locacoes","Locacoes");
        adicionarBotao(botoes,"Devolucoes","Devolucoes"); adicionarBotao(botoes,"Relatorios","Relatorios");
        menu.add(botoes,BorderLayout.CENTER);
        JButton sair=new JButton("Sair"); sair.addActionListener(e->{
            try {
                service.salvarTudo();
                dispose();
            } catch (IllegalStateException erro) {
                JOptionPane.showMessageDialog(this, erro.getMessage(), "Erro ao salvar", JOptionPane.ERROR_MESSAGE);
            }
        });
        JPanel rodape=new JPanel(new BorderLayout()); rodape.setOpaque(false); rodape.setBorder(new EmptyBorder(10,12,18,12));
        rodape.add(sair,BorderLayout.CENTER); menu.add(rodape,BorderLayout.SOUTH);
        return menu;
    }

    private void adicionarBotao(JPanel painel,String texto,String acao) {
        JButton botao=new JButton(texto); botao.setFocusPainted(false); botao.setHorizontalAlignment(SwingConstants.LEFT);
        botao.setFont(new Font("Arial",Font.PLAIN,14)); botao.addActionListener(e->abrirTela(acao)); painel.add(botao);
    }

    private JPanel criarAreaPrincipal() {
        JPanel p=new JPanel(new BorderLayout());
        JPanel topo=new JPanel(new BorderLayout()); topo.setBackground(Color.WHITE); topo.setBorder(new EmptyBorder(18,22,18,22));
        JLabel titulo=new JLabel("Painel de gerenciamento"); titulo.setFont(new Font("Arial",Font.BOLD,22));
        JLabel descricao=new JLabel("Sistema de gerenciamento de locacoes de veiculos");
        JPanel textos=new JPanel(new GridLayout(2,1,0,4)); textos.setOpaque(false); textos.add(titulo); textos.add(descricao);
        topo.add(textos,BorderLayout.CENTER); p.add(topo,BorderLayout.NORTH);
        desktopPane=new JDesktopPane(); desktopPane.setBackground(new Color(238,242,247));
        p.add(desktopPane,BorderLayout.CENTER); return p;
    }

    private JPanel criarRodape() {
        JPanel p=new JPanel(new BorderLayout()); p.setBorder(new EmptyBorder(5,12,5,12));
        lblStatus=new JLabel("Pronto"); p.add(lblStatus,BorderLayout.WEST); return p;
    }

    private void abrirTela(String nome) {
        if ("Inicio".equals(nome)) {
            lblStatus.setText("Painel inicial do Rota Segura");
            return;
        }

        JInternalFrame tela = telasAbertas.get(nome);
        if (tela == null || tela.isClosed()) {
            switch (nome) {
                case "Clientes": tela = new TelaClientes(service); break;
                case "Veiculos": tela = new TelaVeiculos(service); break;
                case "Locacoes": tela = new TelaLocacoes(service); break;
                case "Devolucoes": tela = new TelaDevolucoes(service); break;
                case "Relatorios": tela = new TelaRelatorios(service); break;
                default: return;
            }
            final String chave = nome;
            tela.setDefaultCloseOperation(JInternalFrame.DISPOSE_ON_CLOSE);
            tela.addInternalFrameListener(new javax.swing.event.InternalFrameAdapter() {
                @Override
                public void internalFrameClosed(javax.swing.event.InternalFrameEvent evento) {
                    telasAbertas.remove(chave);
                }
            });
            telasAbertas.put(nome, tela);
            desktopPane.add(tela);
            tela.setVisible(true);
        }

        try {
            if (tela.isIcon()) tela.setIcon(false);
            tela.setSelected(true);
            tela.toFront();
        } catch (PropertyVetoException ignorada) {
            // A tela continua aberta mesmo se o Swing impedir a seleção momentaneamente.
        }
        lblStatus.setText("Modulo aberto: " + nome);
    }
}
