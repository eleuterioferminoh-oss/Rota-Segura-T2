package com.rotasegura.main;

import com.rotasegura.model.Cliente;
import com.rotasegura.model.Contrato;
import com.rotasegura.model.Popular;
import com.rotasegura.model.StatusVeiculo;
import java.time.LocalDate;

/** Testa a reconstrução de contratos ativos e encerrados vindos do MySQL. */
public class TesteReconstrucaoContrato {
    public static void main(String[] args) throws Exception {
        Cliente cliente = new Cliente("52998224725", "Maria Silva", "11999998888",
                "maria@email.com", 30);
        Popular veiculoAtivo = new Popular("ABC1D23", "Fiat", "Argo", 2023, 15000);
        LocalDate inicio = LocalDate.now().minusDays(4);
        LocalDate fim = LocalDate.now().minusDays(1);

        Contrato ativo = Contrato.reconstruir("A1B2C3D4", cliente, veiculoAtivo,
                inicio, fim, null, 300.00, 60.00, 20.00, 380.00, true);
        exigir(ativo.isAtivo(), "Contrato ativo foi reconstruído como fechado.");
        exigir(veiculoAtivo.getStatus() == StatusVeiculo.OCUPADO,
                "Veículo de contrato ativo não foi marcado como ocupado.");
        exigir(ativo.getId().equals("A1B2C3D4"), "Identificador do contrato foi alterado.");
        exigir(Math.abs(ativo.getValorTotal() - 380.00) < 0.001,
                "Valor persistido não foi preservado.");

        Popular veiculoFechado = new Popular("DEF2E34", "Fiat", "Cronos", 2022, 25000);
        Contrato fechado = Contrato.reconstruir("E5F6A7B8", cliente, veiculoFechado,
                inicio, fim, LocalDate.now().minusDays(2), 200.00, 40.00, 20.00,
                260.00, false);
        exigir(!fechado.isAtivo(), "Contrato fechado foi reconstruído como ativo.");
        exigir(fechado.getDataDevolucao() != null, "Data de devolução não foi recuperada.");
        exigir(Math.abs(fechado.getValorTotal() - 260.00) < 0.001,
                "Total do contrato fechado não foi preservado.");

        System.out.println("TESTE RECONSTRUCAO CONTRATO OK");
    }

    private static void exigir(boolean condicao, String mensagem) {
        if (!condicao) throw new AssertionError(mensagem);
    }
}
