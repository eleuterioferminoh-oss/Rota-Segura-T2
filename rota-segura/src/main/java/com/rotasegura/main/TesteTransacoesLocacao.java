package com.rotasegura.main;

import com.rotasegura.model.Cliente;
import com.rotasegura.model.Contrato;
import com.rotasegura.model.Popular;
import com.rotasegura.model.Veiculo;
import com.rotasegura.service.LocadoraService;
import com.rotasegura.service.PersistenciaService;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

/**
 * Testa o fluxo de locacao/devolucao e a reversao em caso de falha ao salvar.
 * Executar como aplicacao Java: com.rotasegura.main.TesteTransacoesLocacao.
 */
public class TesteTransacoesLocacao {

    private static class PersistenciaControlada extends PersistenciaService {
        private boolean falhar;

        PersistenciaControlada(String diretorio) {
            super(diretorio);
        }

        void ativarFalha(boolean valor) {
            falhar = valor;
        }

        @Override
        public void salvarDados(List<Cliente> clientes, List<Veiculo> veiculos,
                                List<Contrato> contratos) throws IOException {
            if (falhar) {
                throw new IOException("Falha simulada para teste.");
            }
            super.salvarDados(clientes, veiculos, contratos);
        }
    }

    public static void main(String[] args) throws Exception {
        Path pasta = Files.createTempDirectory("rota-transacoes-");
        PersistenciaControlada persistencia = new PersistenciaControlada(pasta.toString());
        LocadoraService service = new LocadoraService(persistencia);

        Cliente cliente = new Cliente("52998224725", "Maria Silva", "11999998888",
                "maria@email.com", 30);
        Veiculo veiculo = new Popular("ABC1D23", "Fiat", "Argo", 2023, 15000);
        service.cadastrarCliente(cliente);
        service.cadastrarVeiculo(veiculo);

        LocalDate inicio = LocalDate.now();
        LocalDate fim = inicio.plusDays(3);

        // Se falhar ao abrir, o contrato nao fica na lista e o carro continua disponivel.
        persistencia.ativarFalha(true);
        try {
            service.abrirLocacao(cliente.getCpf(), veiculo.getPlaca(), inicio, fim);
            throw new AssertionError("A abertura deveria falhar na persistencia.");
        } catch (IllegalStateException esperado) {
            exigir(service.listarContratos().isEmpty(), "Contrato permaneceu na memoria apos falha.");
            exigir(veiculo.isDisponivel(), "Veiculo nao foi liberado apos falha na abertura.");
            System.out.println("[OK] Falha ao abrir: estado em memoria revertido.");
        }

        persistencia.ativarFalha(false);
        Contrato contrato = service.abrirLocacao(cliente.getCpf(), veiculo.getPlaca(), inicio, fim);
        double valorPrevisto = contrato.getValorTotal();
        exigir(contrato.isAtivo(), "Contrato deveria estar ativo.");
        exigir(!veiculo.isDisponivel(), "Veiculo deveria estar ocupado.");

        // Se falhar ao devolver, o contrato e o carro devem voltar ao estado anterior.
        persistencia.ativarFalha(true);
        try {
            service.devolverVeiculo(contrato.getId(), LocalDate.now());
            throw new AssertionError("A devolucao deveria falhar na persistencia.");
        } catch (IllegalStateException esperado) {
            exigir(contrato.isAtivo(), "Contrato foi fechado apesar da falha ao salvar.");
            exigir(contrato.getDataDevolucao() == null, "Data de devolucao nao foi revertida.");
            exigir(veiculo.getStatus().name().equals("OCUPADO"), "Veiculo nao voltou a OCUPADO.");
            exigir(Math.abs(contrato.getValorTotal() - valorPrevisto) < 0.001,
                    "Valores previstos nao foram restaurados.");
            System.out.println("[OK] Falha ao devolver: contrato, valores e veiculo revertidos.");
        }

        persistencia.ativarFalha(false);
        Contrato fechado = service.devolverVeiculo(contrato.getId(), LocalDate.now());
        exigir(!fechado.isAtivo(), "Contrato deveria estar fechado.");
        exigir(veiculo.isDisponivel(), "Veiculo deveria estar disponivel apos devolucao.");
        exigir(service.listarContratosAtivos().isEmpty(), "Ainda existe contrato ativo.");
        exigir(service.listarContratosFechados().size() == 1, "Historico nao registrou o contrato fechado.");
        System.out.println("[OK] Fluxo normal de abertura e devolucao.");
        System.out.println("=== TODOS OS TESTES DE LOCACAO/DEVOLUCAO PASSARAM ===");
    }

    private static void exigir(boolean condicao, String mensagem) {
        if (!condicao) throw new AssertionError(mensagem);
    }
}
