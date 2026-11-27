package com.rotasegura.model;

import com.rotasegura.exception.DataInvalidaException;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * =====================================================================
 * CLASSE: Contrato
 * =====================================================================
 * Representa um contrato de locacao (do momento da abertura ate o
 * fechamento/devolucao).
 *
 * CONCEITOS DEMONSTRADOS:
 * -----------------------
 * - POLIMORFISMO via interface Imprimivel: gerarDocumento() monta o
 *   comprovante completo; imprimir() exibe no console.
 * - ENCAPSULAMENTO: atributos private; valores so sao alterados pelos
 *   metodos de negocio (construtor e devolver()).
 * - Calculos dinamicos: usa os metodos polimorficos do Veiculo
 *   (calcularDiaria, calcularSeguro, calcularManutencao) para obter
 *   o valor correto conforme a categoria.
 *
 * Ciclo de vida:
 *   1) Construtor cria o contrato ATIVO e marca o veiculo como OCUPADO
 *      (isso e feito pelo LocadoraService).
 *   2) devolver() fecha o contrato, recalcula valores com a data real
 *      e libera o veiculo (status = DISPONIVEL).
 */
public class Contrato implements Imprimivel, Serializable {

    private static final long serialVersionUID = 1L;

    /** Formatador padrao de datas no padrao brasileiro. */
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    // ---------- ATRIBUTOS ----------
    private final String id;                 // identificador unico (8 caracteres)
    private Cliente cliente;                 // quem alugou (reassociado ao carregar os arquivos)
    private Veiculo veiculo;                 // qual veiculo (reassociado ao carregar os arquivos)
    private final LocalDate dataInicio;      // inicio da locacao
    private LocalDate dataFimPrevista;       // previsao de devolucao
    private LocalDate dataDevolucao;         // null enquanto o contrato estiver ativo
    private double valorDiarias;
    private double valorSeguro;
    private double valorManutencao;
    private double valorTotal;
    private boolean ativo;                   // true = em andamento; false = fechado

    /**
     * Cria um novo contrato.
     * Valida as datas e calcula os valores PREVISTOS com base no periodo informado.
     *
     * @throws DataInvalidaException se as datas forem inconsistentes
     */
    public Contrato(Cliente cliente, Veiculo veiculo, LocalDate dataInicio, LocalDate dataFimPrevista)
            throws DataInvalidaException {
        if (cliente == null) {
            throw new IllegalArgumentException("Cliente do contrato nao pode ser nulo.");
        }
        if (veiculo == null) {
            throw new IllegalArgumentException("Veiculo do contrato nao pode ser nulo.");
        }
        validarDatas(dataInicio, dataFimPrevista);
        // Gera um ID curto e legivel a partir de um UUID
        this.id = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        this.cliente = cliente;
        this.veiculo = veiculo;
        this.dataInicio = dataInicio;
        this.dataFimPrevista = dataFimPrevista;
        this.dataDevolucao = null;
        this.ativo = true;
        recalcularValoresPrevistos();
    }

    /**
     * Valida regras basicas de datas de locacao.
     * - Nenhuma data pode ser nula
     * - Fim deve ser ESTRITAMENTE posterior ao inicio
     * - Inicio nao pode ser no passado distante
     */
    private void validarDatas(LocalDate inicio, LocalDate fim) throws DataInvalidaException {
        if (inicio == null || fim == null) {
            throw new DataInvalidaException("Datas de inicio e fim nao podem ser nulas.");
        }
        if (fim.isBefore(inicio) || fim.isEqual(inicio)) {
            throw new DataInvalidaException(
                    "Data de devolucao prevista deve ser posterior a data de inicio.");
        }
        if (inicio.isBefore(LocalDate.now().minusDays(1))) {
            throw new DataInvalidaException("Data de inicio nao pode ser no passado distante.");
        }
    }

    /**
     * Calcula diarias + seguro + manutencao com base no periodo PREVISTO.
     * Chama os metodos polimorficos do veiculo (diaria/seguro mudam conforme categoria).
     */
    private void recalcularValoresPrevistos() {
        long dias = ChronoUnit.DAYS.between(dataInicio, dataFimPrevista);
        if (dias < 1) dias = 1;
        recalcularValores(dias);
    }

    /**
     * Calcula e arredonda cada componente para centavos antes de somar.
     * BigDecimal evita erros comuns de precisao binaria do tipo double.
     */
    private void recalcularValores(long dias) {
        BigDecimal quantidadeDias = BigDecimal.valueOf(dias);
        BigDecimal diarias = BigDecimal.valueOf(veiculo.calcularDiaria())
                .multiply(quantidadeDias).setScale(2, RoundingMode.HALF_UP);
        BigDecimal seguro = BigDecimal.valueOf(veiculo.calcularSeguro())
                .multiply(quantidadeDias).setScale(2, RoundingMode.HALF_UP);
        BigDecimal manutencao = BigDecimal.valueOf(veiculo.calcularManutencao())
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = diarias.add(seguro).add(manutencao)
                .setScale(2, RoundingMode.HALF_UP);

        this.valorDiarias = diarias.doubleValue();
        this.valorSeguro = seguro.doubleValue();
        this.valorManutencao = manutencao.doubleValue();
        this.valorTotal = total.doubleValue();
    }

    /**
     * Realiza a DEVOLUCAO do veiculo e FECHA o contrato.
     * Recalcula os valores com a data EFETIVA de devolucao
     * (pode ser diferente da prevista — antecipacao ou atraso).
     *
     * @param dataDevolucaoEfetiva data real em que o cliente devolveu o carro
     * @throws DataInvalidaException se o contrato ja estiver fechado ou a data for invalida
     */
    public void devolver(LocalDate dataDevolucaoEfetiva) throws DataInvalidaException {
        if (!ativo) {
            throw new DataInvalidaException("Contrato ja esta fechado.");
        }
        if (dataDevolucaoEfetiva == null) {
            throw new DataInvalidaException("Data de devolucao nao pode ser nula.");
        }
        if (dataDevolucaoEfetiva.isBefore(dataInicio)) {
            throw new DataInvalidaException(
                    "Data de devolucao nao pode ser anterior a data de inicio da locacao.");
        }
        if (dataDevolucaoEfetiva.isAfter(LocalDate.now())) {
            throw new DataInvalidaException(
                    "A data de devolucao nao pode ser futura.");
        }
        this.dataDevolucao = dataDevolucaoEfetiva;

        // Recalcula com o periodo real
        long dias = ChronoUnit.DAYS.between(dataInicio, dataDevolucaoEfetiva);
        if (dias < 1) dias = 1;

        recalcularValores(dias);

        this.ativo = false;
        // Libera o veiculo para nova locacao
        this.veiculo.setStatus(StatusVeiculo.DISPONIVEL);
    }

    /**
     * Desfaz uma devolucao quando a persistencia falha.
     * Mantem o contrato ativo e o veiculo ocupado, restaurando os valores previstos.
     * Este metodo e utilizado pelo LocadoraService para manter o estado em memoria
     * consistente com os arquivos .dat.
     */
    public void reverterDevolucao() {
        if (ativo || dataDevolucao == null) {
            throw new IllegalStateException("Nao existe devolucao para reverter.");
        }
        this.dataDevolucao = null;
        this.ativo = true;
        recalcularValoresPrevistos();
        this.veiculo.setStatus(StatusVeiculo.OCUPADO);
    }

    /**
     * Reassocia o contrato aos objetos oficiais carregados pelo LocadoraService.
     *
     * Os clientes, veiculos e contratos sao gravados em arquivos separados.
     * Ao ler cada arquivo, a serializacao cria instancias independentes.
     * Sem esta reassociacao, a devolucao poderia liberar apenas uma copia
     * do veiculo, deixando o veiculo oficial marcado como OCUPADO.
     */
    public void reassociarEntidades(Cliente clienteOficial, Veiculo veiculoOficial) {
        if (clienteOficial == null || veiculoOficial == null) {
            throw new IllegalArgumentException("Cliente e veiculo do contrato devem existir.");
        }
        if (!this.cliente.getCpf().equals(clienteOficial.getCpf())) {
            throw new IllegalArgumentException("O cliente informado nao corresponde ao contrato.");
        }
        if (!this.veiculo.getPlaca().equals(veiculoOficial.getPlaca())) {
            throw new IllegalArgumentException("O veiculo informado nao corresponde ao contrato.");
        }
        this.cliente = clienteOficial;
        this.veiculo = veiculoOficial;
        if (ativo) {
            this.veiculo.setStatus(StatusVeiculo.OCUPADO);
        }
    }

    /** Reconstrói um contrato persistido no banco, preservando seu identificador e valores. */
    public static Contrato reconstruir(String id, Cliente cliente, Veiculo veiculo,
            LocalDate dataInicio, LocalDate dataFimPrevista, LocalDate dataDevolucao,
            double valorDiarias, double valorSeguro, double valorManutencao,
            double valorTotal, boolean ativo) {
        if (id == null || !id.matches("[A-Fa-f0-9]{8}"))
            throw new IllegalArgumentException("Identificador de contrato inválido.");
        if (cliente == null || veiculo == null || dataInicio == null || dataFimPrevista == null
                || !dataFimPrevista.isAfter(dataInicio))
            throw new IllegalArgumentException("Dados do contrato persistido são inválidos.");
        if ((ativo && dataDevolucao != null) || (!ativo && dataDevolucao == null))
            throw new IllegalArgumentException("Estado e data de devolução do contrato são inconsistentes.");
        if (dataDevolucao != null && dataDevolucao.isBefore(dataInicio))
            throw new IllegalArgumentException("Data de devolução anterior ao início do contrato.");
        Contrato c = new Contrato(cliente, veiculo, dataInicio, dataFimPrevista, id);
        c.dataDevolucao = dataDevolucao;
        c.valorDiarias = valorDiarias;
        c.valorSeguro = valorSeguro;
        c.valorManutencao = valorManutencao;
        c.valorTotal = valorTotal;
        c.ativo = ativo;
        if (ativo) veiculo.setStatus(StatusVeiculo.OCUPADO);
        return c;
    }

    /** Construtor exclusivo para reconstrução de registros históricos já validados. */
    private Contrato(Cliente cliente, Veiculo veiculo, LocalDate inicio, LocalDate fim, String id) {
        this.id = id;
        this.cliente = cliente;
        this.veiculo = veiculo;
        this.dataInicio = inicio;
        this.dataFimPrevista = fim;
        this.dataDevolucao = null;
        this.ativo = true;
        recalcularValoresPrevistos();
    }

    // ---------- GETTERS ----------

    public String getId() { return id; }
    public Cliente getCliente() { return cliente; }
    public Veiculo getVeiculo() { return veiculo; }
    public LocalDate getDataInicio() { return dataInicio; }
    public LocalDate getDataFimPrevista() { return dataFimPrevista; }
    public LocalDate getDataDevolucao() { return dataDevolucao; }
    public double getValorDiarias() { return valorDiarias; }
    public double getValorSeguro() { return valorSeguro; }
    public double getValorManutencao() { return valorManutencao; }
    public double getValorTotal() { return valorTotal; }
    public boolean isAtivo() { return ativo; }

    /**
     * Quantidade de dias efetivamente cobrados.
     * Se ainda ativo, usa a data prevista; se fechado, usa a data de devolucao.
     */
    public long getDiasLocados() {
        LocalDate fim = (dataDevolucao != null) ? dataDevolucao : dataFimPrevista;
        long dias = ChronoUnit.DAYS.between(dataInicio, fim);
        return dias < 1 ? 1 : dias;
    }

    // ---------- IMPLEMENTACAO DA INTERFACE Imprimivel (POLIMORFISMO) ----------

    /**
     * Gera o texto completo do contrato / comprovante de devolucao.
     * Layout em formato de "recibo" legivel no console e em arquivo .txt.
     */
    @Override
    public String gerarDocumento() {
        StringBuilder sb = new StringBuilder();
        sb.append("============================================================\n");
        sb.append("           LOCADORA ROTA SEGURA - CONTRATO DE LOCACAO\n");
        sb.append("============================================================\n");
        sb.append(String.format("Contrato No: %s%n", id));
        sb.append(String.format("Status     : %s%n", ativo ? "ATIVO" : "FECHADO"));
        sb.append("------------------------------------------------------------\n");
        sb.append("CLIENTE\n");
        sb.append(String.format("  Nome : %s%n", cliente.getNome()));
        sb.append(String.format("  CPF  : %s%n", formatarCpf(cliente.getCpf())));
        sb.append(String.format("  Tel  : %s%n", cliente.getTelefone()));
        sb.append(String.format("  Email: %s%n", cliente.getEmail()));
        sb.append("------------------------------------------------------------\n");
        sb.append("VEICULO\n");
        sb.append(String.format("  Categoria: %s%n", veiculo.getCategoria()));
        sb.append(String.format("  Marca/Modelo: %s %s%n", veiculo.getMarca(), veiculo.getModelo()));
        sb.append(String.format("  Placa: %s | Ano: %d%n", veiculo.getPlaca(), veiculo.getAno()));
        sb.append(String.format("  Km atual: %.0f%n", veiculo.getQuilometragem()));
        sb.append("------------------------------------------------------------\n");
        sb.append("PERIODO\n");
        sb.append(String.format("  Inicio           : %s%n", dataInicio.format(FMT)));
        sb.append(String.format("  Fim previsto     : %s%n", dataFimPrevista.format(FMT)));
        if (dataDevolucao != null) {
            sb.append(String.format("  Devolucao efetiva: %s%n", dataDevolucao.format(FMT)));
        }
        sb.append(String.format("  Dias             : %d%n", getDiasLocados()));
        sb.append("------------------------------------------------------------\n");
        sb.append("VALORES\n");
        sb.append(String.format("  Diarias (%d x R$ %.2f): R$ %.2f%n",
                getDiasLocados(), veiculo.calcularDiaria(), valorDiarias));
        sb.append(String.format("  Seguro                    : R$ %.2f%n", valorSeguro));
        sb.append(String.format("  Taxa de manutencao        : R$ %.2f%n", valorManutencao));
        sb.append("------------------------------------------------------------\n");
        sb.append(String.format("  TOTAL A PAGAR            : R$ %.2f%n", valorTotal));
        sb.append("============================================================\n");
        if (!ativo) {
            sb.append("          *** COMPROVANTE DE DEVOLUCAO / FECHAMENTO ***\n");
            sb.append("============================================================\n");
        }
        return sb.toString();
    }

    /** Formata CPF no padrao 000.000.000-00 para exibicao. */
    private String formatarCpf(String cpf) {
        if (cpf == null || cpf.length() != 11) return cpf;
        return cpf.substring(0, 3) + "." + cpf.substring(3, 6) + "." +
               cpf.substring(6, 9) + "-" + cpf.substring(9);
    }

    /** Resumo de uma linha para listagens no menu. */
    @Override
    public String toString() {
        return String.format("Contrato %s | %s | %s %s | %s a %s | R$ %.2f | %s",
                id, cliente.getNome(), veiculo.getMarca(), veiculo.getModelo(),
                dataInicio.format(FMT),
                (dataDevolucao != null ? dataDevolucao : dataFimPrevista).format(FMT),
                valorTotal, ativo ? "ATIVO" : "FECHADO");
    }
}
