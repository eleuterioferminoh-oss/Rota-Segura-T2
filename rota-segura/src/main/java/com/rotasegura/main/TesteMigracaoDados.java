package com.rotasegura.main;

import com.rotasegura.migracao.MigradorDadosMySQL;
import com.rotasegura.service.PersistenciaService;

/** Testa a leitura e a consistencia dos arquivos .dat sem acessar o MySQL. */
public class TesteMigracaoDados {
    public static void main(String[] args) {
        String pasta = args.length > 0 ? args[0] : "data";
        PersistenciaService persistencia = new PersistenciaService(pasta);
        var clientes = persistencia.carregarClientes();
        var veiculos = persistencia.carregarVeiculos();
        var contratos = persistencia.carregarContratos();
        MigradorDadosMySQL.validar(clientes, veiculos, contratos);
        System.out.println("TESTE DE PRE-MIGRACAO OK");
        System.out.println("Clientes: " + clientes.size() + " | Veiculos: " + veiculos.size()
                + " | Contratos: " + contratos.size());
    }
}
