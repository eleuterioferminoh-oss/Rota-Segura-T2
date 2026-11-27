package com.rotasegura.main;

import com.rotasegura.model.Cliente;
import com.rotasegura.model.Contrato;
import com.rotasegura.model.Popular;
import com.rotasegura.model.Sedan;
import com.rotasegura.model.SUV;
import com.rotasegura.service.LocadoraService;
import com.rotasegura.service.PersistenciaService;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

/** Testes automatizados do relatorio de fechamento, sem usar os dados reais. */
public class TesteRelatorio {
    public static void main(String[] args) throws Exception {
        Path pasta = Files.createTempDirectory("rota-relatorio-");
        LocadoraService service = new LocadoraService(new PersistenciaService(pasta.toString()));

        Cliente cliente = new Cliente("52998224725", "Maria Silva", "11999998888",
                "maria@email.com", 30);
        service.cadastrarCliente(cliente);
        service.cadastrarVeiculo(new Popular("ABC1D23", "Fiat", "Argo", 2023, 15000));
        service.cadastrarVeiculo(new Sedan("DEF2E34", "Toyota", "Corolla", 2022, 30000));
        service.cadastrarVeiculo(new SUV("GHI3F45", "Jeep", "Compass", 2024, 8000));

        Contrato encerrado = service.abrirLocacao("52998224725", "ABC1D23",
                LocalDate.now().minusDays(1), LocalDate.now().plusDays(2));
        service.devolverVeiculo(encerrado.getId(), LocalDate.now());

        Contrato segundoEncerrado = service.abrirLocacao("52998224725", "DEF2E34",
                LocalDate.now().minusDays(1), LocalDate.now().plusDays(2));
        service.devolverVeiculo(segundoEncerrado.getId(), LocalDate.now());

        service.abrirLocacao("52998224725", "GHI3F45",
                LocalDate.now(), LocalDate.now().plusDays(2));

        String relatorio = service.gerarRelatorioFechamento();
        exigir(relatorio.contains("Faturamento realizado"), "Faturamento nao apareceu.");
        exigir(relatorio.contains("Detalhamento dos contratos fechados"), "Detalhamento ausente.");
        exigir(relatorio.contains(encerrado.getId()), "Contrato Popular fechado nao foi listado.");
        exigir(relatorio.contains(segundoEncerrado.getId()), "Contrato Sedan fechado nao foi listado.");
        exigir(relatorio.contains("Faturamento por categoria"), "Faturamento por categoria ausente.");
        exigir(relatorio.contains("SUV"), "Categoria SUV ausente.");
        exigir(relatorio.contains("Contratos ainda ativos"), "Secao de ativos ausente.");
        exigir(relatorio.contains("valores de contratos ativos sao previsoes"),
                "Aviso sobre valores previstos ausente.");

        service.exportarRelatorioFechamento();
        Path arquivo = pasta.resolve("relatorio_fechamento.txt");
        exigir(Files.exists(arquivo), "Arquivo TXT nao foi criado.");
        String exportado = Files.readString(arquivo);
        exigir(exportado.equals(relatorio), "Conteudo exportado difere do relatorio exibido.");

        System.out.println("TESTE RELATORIO OK");
    }

    private static void exigir(boolean condicao, String mensagem) {
        if (!condicao) throw new AssertionError(mensagem);
    }
}
