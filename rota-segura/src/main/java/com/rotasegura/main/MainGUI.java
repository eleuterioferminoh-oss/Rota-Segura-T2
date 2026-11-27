package com.rotasegura.main;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import com.rotasegura.gui.TelaPrincipal;
import com.rotasegura.service.LocadoraService;
import com.rotasegura.service.PersistenciaService;

public class MainGUI {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); }
            catch (Exception e) { System.err.println("Nao foi possivel aplicar o tema do sistema: " + e.getMessage()); }

            boolean usarMySQL = "true".equalsIgnoreCase(System.getenv("ROTA_SEGURA_USAR_MYSQL"));
            PersistenciaService persistencia = new PersistenciaService("data");
            try {
                LocadoraService service = new LocadoraService(persistencia, usarMySQL);
                TelaPrincipal tela = new TelaPrincipal(service);
                tela.setVisible(true);
                if (usarMySQL) {
                    JOptionPane.showMessageDialog(tela,
                            "Modo MySQL ativado. Clientes, veículos, locações e devoluções usam o banco de dados.",
                            "Integração MySQL", JOptionPane.INFORMATION_MESSAGE);
                }
            } catch (IllegalStateException erro) {
                JOptionPane.showMessageDialog(null, erro.getMessage(), "Falha ao iniciar", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
