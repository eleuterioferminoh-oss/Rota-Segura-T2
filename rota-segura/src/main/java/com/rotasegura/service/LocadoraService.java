package com.rotasegura.service;

import com.rotasegura.exception.*;
import com.rotasegura.model.*;
import com.rotasegura.dao.ClienteDAO;
import com.rotasegura.dao.VeiculoDAO;
import com.rotasegura.dao.ContratoDAO;
import java.sql.SQLException;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * =====================================================================
 * CLASSE: LocadoraService
 * =====================================================================
 * Nucleo de REGRAS DE NEGOCIO da locadora.
 *
 * =====================================================================
 * GENERICS / TIPOS GENERICOS (conceito obrigatorio do TP)
 * =====================================================================
 * Generics permitem parametrizar tipos em classes e interfaces.
 * Em vez de usar List "crua" (que aceita qualquer Object), usamos:
 *
 *     List<Cliente>   — so aceita objetos Cliente
 *     List<Veiculo>   — so aceita objetos Veiculo (e subclasses!)
 *     List<Contrato>  — so aceita objetos Contrato
 *
 * Vantagens:
 *   1) SEGURANCA EM TEMPO DE COMPILACAO
 *      clientes.add(new Popular(...));  // ERRO de compilacao!
 *      O compilador impede misturar tipos e evita ClassCastException
 *      em tempo de execucao.
 *
 *   2) CODIGO MAIS CLARO
 *      Quem le List<Cliente> ja sabe que cada elemento e um Cliente.
 *      Nao precisa de casts manuais: Cliente c = clientes.get(0);
 *
 *   3) FUNCIONA COM HERANCA
 *      List<Veiculo> pode guardar Popular, Sedan e SUV porque
 *      todos SAO Veiculo (polimorfismo + generics juntos).
 *
 *   4) METODOS QUE DEVOLVEM COLECOES TIPADAS
 *      listarClientes() retorna List<Cliente>
 *      listarVeiculosDisponiveis() retorna List<Veiculo>
 *      O chamador sabe exatamente o que vai receber.
 *
 * Onde mais aparece Generics neste projeto:
 *   - PersistenciaService.salvarClientes(List<Cliente>)
 *   - PersistenciaService.carregarClientes() -> List<Cliente>
 *   - Optional<Cliente>, Optional<Veiculo>, Optional<Contrato>
 *   - Stream API: veiculos.stream().filter(...).collect(...)
 *
 * Outros conceitos nesta classe:
 *   - RESILIENCIA: valida veiculo ocupado, datas, cliente inexistente
 *   - POLIMORFISMO: chama metodos de Veiculo sem saber a subclasse
 *
 * Esta classe NAO conhece o console (Scanner). Ela apenas processa
 * dados e devolve resultados. A interacao com o usuario fica no Main.
 */
public class LocadoraService {

    // =================================================================
    // COLECOES GENERICAS — requisito de Tipos Genericos do TP
    // =================================================================
    // List<T> e uma interface generica do Java (java.util.List).
    // O parametro <T> fixa o tipo dos elementos:
    //
    //   List<Cliente>  -> T = Cliente
    //   List<Veiculo>  -> T = Veiculo  (aceita Popular, Sedan, SUV)
    //   List<Contrato> -> T = Contrato
    //
    // private final: encapsulamento — so esta classe manipula as listas;
    // metodos publicos devolvem copias (new ArrayList<>(...)).
    private final List<Cliente> clientes;
    private final List<Veiculo> veiculos;
    private final List<Contrato> contratos;

    /** Servico de persistencia injetado no construtor. */
    private final PersistenciaService persistencia;
    private final boolean usarMySQL;
    private final ClienteDAO clienteDAO = new ClienteDAO();
    private final VeiculoDAO veiculoDAO = new VeiculoDAO();
    private final ContratoDAO contratoDAO = new ContratoDAO();

    /**
     * Ao criar o servico, carrega automaticamente o historico gravado em disco.
     * Se for a primeira execucao, as listas ficam vazias.
     *
     * GENERICS na inicializacao:
     *   new ArrayList<>(outraLista) cria um ArrayList tipado com os
     *   mesmos elementos. O diamante <> (Java 7+) infere o tipo a partir
     *   da declaracao da variavel (List<Cliente>, List<Veiculo>, etc.).
     */
    public LocadoraService(PersistenciaService persistencia) {
        this(persistencia, false);
    }

    /**
     * Inicializa o serviço usando MySQL para clientes, veículos e contratos
     * quando usarMySQL=true. No modo local, carrega os arquivos .dat.
     */
    public LocadoraService(PersistenciaService persistencia, boolean usarMySQL) {
        this.persistencia = persistencia;
        this.usarMySQL = usarMySQL;
        try {
            if (usarMySQL) {
                this.clientes = new ArrayList<>(clienteDAO.listarTodos());
                this.veiculos = new ArrayList<>(veiculoDAO.listarTodos());
                this.contratos = new ArrayList<>(contratoDAO.listarTodos(this.clientes, this.veiculos));
            } else {
                this.clientes = new ArrayList<>(persistencia.carregarClientes());
                this.veiculos = new ArrayList<>(persistencia.carregarVeiculos());
                this.contratos = new ArrayList<>(persistencia.carregarContratos());
                reconectarReferenciasContratos();
            }
        } catch (SQLException erro) {
            throw new IllegalStateException("Nao foi possivel carregar clientes e veiculos do MySQL: " + erro.getMessage(), erro);
        }
    }

    public boolean isUsandoMySQL() { return usarMySQL; }

    private void exigirPersistenciaDeContratosDisponivel() {
        // A persistência de contratos está disponível tanto no modo local
        // quanto no MySQL. O método é mantido como ponto central de política.
    }

    private void verificarErroBanco(SQLException erro) {
        throw new IllegalStateException("Falha ao salvar no MySQL: " + erro.getMessage(), erro);
    }

    /**
     * Reassocia os contratos carregados aos mesmos objetos presentes nas
     * listas oficiais de clientes e veiculos. Isso e necessario porque cada
     * arquivo .dat e desserializado separadamente.
     */
    private void reconectarReferenciasContratos() {
        for (Contrato contrato : contratos) {
            Cliente clienteOficial = clientes.stream()
                    .filter(c -> c.getCpf().equals(contrato.getCliente().getCpf()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException(
                            "O contrato " + contrato.getId()
                            + " referencia um cliente que nao foi encontrado nos arquivos."));

            Veiculo veiculoOficial = veiculos.stream()
                    .filter(v -> v.getPlaca().equals(contrato.getVeiculo().getPlaca()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException(
                            "O contrato " + contrato.getId()
                            + " referencia um veiculo que nao foi encontrado nos arquivos."));

            contrato.reassociarEntidades(clienteOficial, veiculoOficial);
        }
    }

    // =================================================================
    // CLIENTES
    // =================================================================

    /**
     * Cadastra um novo cliente, impedindo CPF duplicado.
     * @throws ClienteInvalidoException se o CPF ja existir
     */
    public void cadastrarCliente(Cliente cliente) throws ClienteInvalidoException {
        if (buscarClientePorCpf(cliente.getCpf()).isPresent()) {
            throw new ClienteInvalidoException(
                    "Ja existe cliente cadastrado com o CPF " + cliente.getCpf());
        }
        if (usarMySQL) {
            try { clienteDAO.inserir(cliente); } catch (SQLException erro) { verificarErroBanco(erro); }
        }
        clientes.add(cliente);
        salvarTudo(); // mantem copia local de seguranca
    }

    /**
     * Busca cliente pelo CPF (aceita formatado ou so digitos).
     * @return Optional - presente se encontrou, vazio caso contrario
     */
    public Optional<Cliente> buscarClientePorCpf(String cpf) {
        String cpfLimpo = cpf == null ? "" : cpf.replaceAll("[^0-9]", "");
        return clientes.stream()
                .filter(c -> c.getCpf().equals(cpfLimpo))
                .findFirst();
    }

    /**
     * Retorna uma COPIA da lista (copia defensiva).
     * Evita que codigo externo altere a colecao interna sem passar pelo servico.
     *
     * GENERICS: o tipo de retorno List<Cliente> garante que o chamador
     * recebe apenas Clientes — sem necessidade de cast.
     */
    public List<Cliente> listarClientes() {
        return new ArrayList<>(clientes);
    }

    /** Atualiza os dados de um cliente existente, preservando o objeto
     * referenciado por contratos anteriores. */
    public void editarCliente(String cpfOriginal, Cliente atualizado)
            throws ClienteInvalidoException {
        Cliente existente = buscarClientePorCpf(cpfOriginal)
                .orElseThrow(() -> new ClienteInvalidoException("Cliente nao encontrado."));

        Cliente outro = buscarClientePorCpf(atualizado.getCpf()).orElse(null);
        if (outro != null && outro != existente) {
            throw new ClienteInvalidoException("Ja existe outro cliente com esse CPF.");
        }

        if (usarMySQL) {
            try { clienteDAO.atualizar(cpfOriginal, atualizado); } catch (SQLException erro) { verificarErroBanco(erro); }
        }
        existente.setCpf(atualizado.getCpf());
        existente.setNome(atualizado.getNome());
        existente.setTelefone(atualizado.getTelefone());
        existente.setEmail(atualizado.getEmail());
        existente.setIdade(atualizado.getIdade());
        salvarTudo();
    }

    /** Impede excluir clientes que tenham contratos no historico. */
    public void excluirCliente(String cpf) throws ClienteInvalidoException {
        Cliente cliente = buscarClientePorCpf(cpf)
                .orElseThrow(() -> new ClienteInvalidoException("Cliente nao encontrado."));
        boolean possuiContrato = contratos.stream()
                .anyMatch(c -> c.getCliente().equals(cliente));
        if (possuiContrato) {
            throw new ClienteInvalidoException(
                    "Nao e possivel excluir este cliente, pois possui historico de locacoes.");
        }
        if (usarMySQL) {
            try { clienteDAO.excluir(cpf); } catch (SQLException erro) { verificarErroBanco(erro); }
        }
        clientes.remove(cliente);
        salvarTudo();
    }

    // =================================================================
    // VEICULOS
    // =================================================================

    /**
     * Cadastra veiculo na frota, impedindo placa duplicada.
     */
    public void cadastrarVeiculo(Veiculo veiculo) throws VeiculoInvalidoException {
        if (buscarVeiculoPorPlaca(veiculo.getPlaca()).isPresent()) {
            throw new VeiculoInvalidoException(
                    "Ja existe veiculo com a placa " + veiculo.getPlaca());
        }
        if (usarMySQL) {
            try { veiculoDAO.inserir(veiculo); } catch (SQLException erro) { verificarErroBanco(erro); }
        }
        veiculos.add(veiculo);
        salvarTudo();
    }

    public Optional<Veiculo> buscarVeiculoPorPlaca(String placa) {
        String placaLimpa = placa == null ? "" :
                placa.trim().toUpperCase().replaceAll("[^A-Z0-9]", "");
        return veiculos.stream()
                .filter(v -> v.getPlaca().equals(placaLimpa))
                .findFirst();
    }

    public List<Veiculo> listarVeiculos() {
        return new ArrayList<>(veiculos);
    }

    /** Atualiza dados cadastrais de um veiculo sem trocar sua categoria. */
    public void editarVeiculo(String placaOriginal, Veiculo atualizado)
            throws VeiculoInvalidoException {
        Veiculo existente = buscarVeiculoPorPlaca(placaOriginal)
                .orElseThrow(() -> new VeiculoInvalidoException("Veiculo nao encontrado."));
        Veiculo outro = buscarVeiculoPorPlaca(atualizado.getPlaca()).orElse(null);
        if (outro != null && outro != existente) {
            throw new VeiculoInvalidoException("Ja existe outro veiculo com essa placa.");
        }
        if (!existente.getClass().equals(atualizado.getClass())) {
            throw new VeiculoInvalidoException(
                    "Nao e permitido alterar a categoria de um veiculo cadastrado.");
        }
        if (usarMySQL) {
            try { veiculoDAO.atualizar(placaOriginal, atualizado); } catch (SQLException erro) { verificarErroBanco(erro); }
        }
        existente.setPlaca(atualizado.getPlaca());
        existente.setMarca(atualizado.getMarca());
        existente.setModelo(atualizado.getModelo());
        existente.setAno(atualizado.getAno());
        existente.setQuilometragem(atualizado.getQuilometragem());
        salvarTudo();
    }

    /** Preserva veiculos que aparecem no historico de contratos. */
    public void excluirVeiculo(String placa) throws VeiculoInvalidoException {
        Veiculo veiculo = buscarVeiculoPorPlaca(placa)
                .orElseThrow(() -> new VeiculoInvalidoException("Veiculo nao encontrado."));
        boolean possuiHistorico = contratos.stream()
                .anyMatch(c -> c.getVeiculo().equals(veiculo));
        if (possuiHistorico) {
            throw new VeiculoInvalidoException(
                    "Nao e possivel excluir um veiculo que possui historico de locacoes.");
        }
        if (usarMySQL) {
            try { veiculoDAO.excluir(placa); } catch (SQLException erro) { verificarErroBanco(erro); }
        }
        veiculos.remove(veiculo);
        salvarTudo();
    }

    /**
     * Filtra apenas veiculos com status DISPONIVEL.
     * GENERICS + Stream: a lista de origem e List<Veiculo>; o resultado
     * do collect tambem e List<Veiculo>. O compilador garante o tipo
     * em toda a cadeia (filter, collect).
     */
    public List<Veiculo> listarVeiculosDisponiveis() {
        return veiculos.stream()
                .filter(Veiculo::isDisponivel) // method reference
                .collect(Collectors.toList());
    }

    public List<Veiculo> listarVeiculosPorCategoria(String categoria) {
        return veiculos.stream()
                .filter(v -> v.getCategoria().equalsIgnoreCase(categoria))
                .collect(Collectors.toList());
    }

    /**
     * Coloca veiculo em manutencao (so se nao estiver ocupado).
     */
    public void colocarEmManutencao(String placa) throws VeiculoIndisponivelException {
        Veiculo v = buscarVeiculoPorPlaca(placa)
                .orElseThrow(() -> new VeiculoIndisponivelException(
                        "Veiculo nao encontrado: " + placa));
        if (v.getStatus() == StatusVeiculo.OCUPADO) {
            throw new VeiculoIndisponivelException(
                    "Nao e possivel colocar em manutencao um veiculo ocupado.");
        }
        if (usarMySQL) {
            try { veiculoDAO.atualizarStatus(placa, StatusVeiculo.MANUTENCAO); } catch (SQLException erro) { verificarErroBanco(erro); }
        }
        v.setStatus(StatusVeiculo.MANUTENCAO);
        salvarTudo();
    }

    public void liberarDeManutencao(String placa) throws VeiculoIndisponivelException {
        Veiculo v = buscarVeiculoPorPlaca(placa)
                .orElseThrow(() -> new VeiculoIndisponivelException(
                        "Veiculo nao encontrado: " + placa));
        if (v.getStatus() != StatusVeiculo.MANUTENCAO) {
            throw new VeiculoIndisponivelException("Veiculo nao esta em manutencao.");
        }
        if (usarMySQL) {
            try { veiculoDAO.atualizarStatus(placa, StatusVeiculo.DISPONIVEL); } catch (SQLException erro) { verificarErroBanco(erro); }
        }
        v.setStatus(StatusVeiculo.DISPONIVEL);
        salvarTudo();
    }

    // =================================================================
    // LOCACOES (abrir / devolver)
    // =================================================================

    /**
     * Abre uma nova locacao.
     * Passos de validacao (RESILIENCIA):
     *   1. Cliente deve existir
     *   2. Veiculo deve existir
     *   3. Veiculo deve estar DISPONIVEL
     *   4. Nao pode haver outro contrato ATIVO para a mesma placa
     *   5. Datas devem ser consistentes (validado dentro de Contrato)
     *
     * Se tudo ok: cria o Contrato, marca veiculo como OCUPADO e persiste.
     */
    public Contrato abrirLocacao(String cpfCliente, String placaVeiculo,
                                 LocalDate dataInicio, LocalDate dataFimPrevista)
            throws ClienteInvalidoException, VeiculoIndisponivelException, DataInvalidaException {

        exigirPersistenciaDeContratosDisponivel();
        Cliente cliente = buscarClientePorCpf(cpfCliente)
                .orElseThrow(() -> new ClienteInvalidoException(
                        "Cliente nao encontrado com CPF: " + cpfCliente));

        Veiculo veiculo = buscarVeiculoPorPlaca(placaVeiculo)
                .orElseThrow(() -> new VeiculoIndisponivelException(
                        "Veiculo nao encontrado: " + placaVeiculo));

        if (!veiculo.isDisponivel()) {
            throw new VeiculoIndisponivelException(
                    "Veiculo " + placaVeiculo + " nao esta disponivel. Status atual: "
                            + veiculo.getStatus());
        }

        // Dupla verificacao: status + existencia de contrato ativo
        boolean jaAlugado = contratos.stream()
                .anyMatch(c -> c.isAtivo() && c.getVeiculo().getPlaca().equals(veiculo.getPlaca()));
        if (jaAlugado) {
            throw new VeiculoIndisponivelException("Veiculo ja possui locacao ativa.");
        }

        Contrato contrato = new Contrato(cliente, veiculo, dataInicio, dataFimPrevista);
        if (usarMySQL) {
            try {
                contratoDAO.abrirLocacao(contrato);
            } catch (SQLException erro) {
                throw new IllegalStateException("Não foi possível abrir a locação no MySQL: " + erro.getMessage(), erro);
            }
        }
        veiculo.setStatus(StatusVeiculo.OCUPADO);
        contratos.add(contrato);
        if (!usarMySQL) {
            try {
                salvarTudo();
            } catch (IllegalStateException erro) {
                contratos.remove(contrato);
                veiculo.setStatus(StatusVeiculo.DISPONIVEL);
                throw erro;
            }
        }
        return contrato;
    }

    /**
     * Devolve o veiculo e fecha o contrato.
     * O metodo devolver() do Contrato recalcula os valores finais
     * e libera o veiculo (status = DISPONIVEL).
     */
    public Contrato devolverVeiculo(String idContrato, LocalDate dataDevolucao)
            throws DataInvalidaException, VeiculoIndisponivelException {

        exigirPersistenciaDeContratosDisponivel();
        Contrato contrato = buscarContratoPorId(idContrato)
                .orElseThrow(() -> new VeiculoIndisponivelException(
                        "Contrato nao encontrado: " + idContrato));

        if (!contrato.isAtivo()) {
            throw new DataInvalidaException("Este contrato ja foi fechado.");
        }

        contrato.devolver(dataDevolucao);
        if (usarMySQL) {
            try {
                contratoDAO.devolver(contrato);
            } catch (SQLException erro) {
                contrato.reverterDevolucao();
                throw new IllegalStateException("Não foi possível concluir a devolução no MySQL: " + erro.getMessage(), erro);
            }
        } else {
            try {
                salvarTudo();
            } catch (IllegalStateException erro) {
                contrato.reverterDevolucao();
                throw erro;
            }
        }
        return contrato;
    }

    public Optional<Contrato> buscarContratoPorId(String id) {
        return contratos.stream()
                .filter(c -> c.getId().equalsIgnoreCase(id))
                .findFirst();
    }

    public List<Contrato> listarContratos() {
        return new ArrayList<>(contratos);
    }

    public List<Contrato> listarContratosAtivos() {
        return contratos.stream()
                .filter(Contrato::isAtivo)
                .collect(Collectors.toList());
    }

    public List<Contrato> listarContratosFechados() {
        return contratos.stream()
                .filter(c -> !c.isAtivo())
                .collect(Collectors.toList());
    }

    // =================================================================
    // RELATORIOS
    // =================================================================

    /**
     * Monta um relatorio de fechamento consolidado (frota, contratos, faturamento).
     * O texto segue o mesmo estilo dos documentos Imprimivel.
     */
    public String gerarRelatorioFechamento() {
        StringBuilder sb = new StringBuilder();
        NumberFormat moeda = NumberFormat.getCurrencyInstance(new Locale.Builder().setLanguage("pt").setRegion("BR").build());
        DateTimeFormatter data = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        List<Contrato> fechados = listarContratosFechados();
        List<Contrato> ativos = listarContratosAtivos();

        BigDecimal faturamento = fechados.stream()
                .map(c -> BigDecimal.valueOf(c.getValorTotal()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        sb.append("============================================================\n");
        sb.append("     RELATORIO DE FECHAMENTO - LOCADORA ROTA SEGURA\n");
        sb.append("============================================================\n");
        sb.append(String.format("Data de emissao                 : %s%n", LocalDate.now().format(data)));
        sb.append(String.format("Total de clientes cadastrados   : %d%n", clientes.size()));
        sb.append(String.format("Total de veiculos na frota      : %d%n", veiculos.size()));
        sb.append(String.format("  - Disponiveis                 : %d%n",
                veiculos.stream().filter(Veiculo::isDisponivel).count()));
        sb.append(String.format("  - Ocupados                    : %d%n",
                veiculos.stream().filter(v -> v.getStatus() == StatusVeiculo.OCUPADO).count()));
        sb.append(String.format("  - Em manutencao               : %d%n",
                veiculos.stream().filter(v -> v.getStatus() == StatusVeiculo.MANUTENCAO).count()));
        sb.append(String.format("Contratos ativos                : %d%n", ativos.size()));
        sb.append(String.format("Contratos fechados              : %d%n", fechados.size()));
        sb.append(String.format("Faturamento realizado           : %s%n", moeda.format(faturamento)));
        sb.append("\n--- Quantidade de veiculos por categoria ---\n");
        for (String categoria : List.of("Popular", "Sedan", "SUV")) {
            long quantidade = veiculos.stream()
                    .filter(v -> v.getCategoria().equalsIgnoreCase(categoria)).count();
            sb.append(String.format("  %-10s: %d veiculo(s)%n", categoria, quantidade));
        }

        sb.append("\n--- Faturamento por categoria (contratos fechados) ---\n");
        for (String categoria : List.of("Popular", "Sedan", "SUV")) {
            BigDecimal totalCategoria = fechados.stream()
                    .filter(c -> c.getVeiculo().getCategoria().equalsIgnoreCase(categoria))
                    .map(c -> BigDecimal.valueOf(c.getValorTotal()))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            sb.append(String.format("  %-10s: %s%n", categoria, moeda.format(totalCategoria)));
        }

        sb.append("\n--- Detalhamento dos contratos fechados ---\n");
        if (fechados.isEmpty()) {
            sb.append("Nenhum contrato foi finalizado ate o momento.\n");
        } else {
            for (Contrato contrato : fechados) {
                sb.append(String.format("  Contrato: %s | Cliente: %s | Veiculo: %s %s (%s)%n",
                        contrato.getId(), contrato.getCliente().getNome(),
                        contrato.getVeiculo().getMarca(), contrato.getVeiculo().getModelo(),
                        contrato.getVeiculo().getPlaca()));
                sb.append(String.format("    Periodo: %s a %s | Dias cobrados: %d%n",
                        contrato.getDataInicio().format(data),
                        contrato.getDataDevolucao().format(data), contrato.getDiasLocados()));
                sb.append(String.format("    Diarias: %s | Seguro: %s | Manutencao: %s | Total: %s%n",
                        moeda.format(BigDecimal.valueOf(contrato.getValorDiarias())),
                        moeda.format(BigDecimal.valueOf(contrato.getValorSeguro())),
                        moeda.format(BigDecimal.valueOf(contrato.getValorManutencao())),
                        moeda.format(BigDecimal.valueOf(contrato.getValorTotal()))));
            }
        }

        sb.append("\n--- Contratos ainda ativos ---\n");
        if (ativos.isEmpty()) {
            sb.append("Nao existem locacoes em andamento.\n");
        } else {
            for (Contrato contrato : ativos) {
                sb.append(String.format("  %s | %s | %s | Previsao: %s | Valor previsto: %s%n",
                        contrato.getId(), contrato.getCliente().getNome(),
                        contrato.getVeiculo().getPlaca(),
                        contrato.getDataFimPrevista().format(data),
                        moeda.format(BigDecimal.valueOf(contrato.getValorTotal()))));
            }
            sb.append("Observacao: valores de contratos ativos sao previsoes e nao compoem o faturamento realizado.\n");
        }
        sb.append("============================================================\n");
        return sb.toString();
    }

    /** Exporta o relatorio consolidado para data/relatorio_fechamento.txt. */
    public void exportarRelatorioFechamento() throws IOException {
        persistencia.exportarDocumentoTexto(
                gerarRelatorioFechamento(), "relatorio_fechamento.txt");
    }

    // =================================================================
    // PERSISTENCIA
    // =================================================================

    /**
     * Grava as tres colecoes em disco.
     * Chamado apos cada operacao que altera o estado do sistema.
     * Erros de I/O sao apenas logados (nao interrompem o fluxo).
     */
    public void salvarTudo() {
        // No modo MySQL, clientes e veiculos ja foram gravados pelos DAOs.
        // Nao sobrescrevemos os arquivos .dat antigos, que devem permanecer
        // intactos ate a etapa de migracao/importacao controlada.
        if (usarMySQL) return;
        try {
            persistencia.salvarDados(clientes, veiculos, contratos);
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Nao foi possivel salvar os dados da locadora. "
                    + "A operacao nao deve ser considerada concluida. Detalhe: "
                    + e.getMessage(), e);
        }
    }

    /**
     * Exporta o comprovante de um contrato para arquivo .txt na pasta data/.
     */
    public void exportarComprovante(Contrato contrato) {
        if (contrato == null) {
            throw new IllegalArgumentException("Contrato nao pode ser nulo.");
        }
        String nome = "comprovante_" + contrato.getId() + ".txt";
        try {
            persistencia.exportarDocumentoTexto(contrato.gerarDocumento(), nome);
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Nao foi possivel exportar o comprovante. Detalhe: " + e.getMessage(), e);
        }
    }
}
