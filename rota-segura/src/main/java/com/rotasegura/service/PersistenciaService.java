package com.rotasegura.service;

import com.rotasegura.model.Cliente;
import com.rotasegura.model.Contrato;
import com.rotasegura.model.Veiculo;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import java.util.ArrayList;
import java.util.List;

/**
 * =====================================================================
 * CLASSE: PersistenciaService
 * =====================================================================
 * Responsavel por GRAVAR e LER os dados do sistema em disco.
 *
 * REQUISITO ATENDIDO: "Persistir os dados em arquivos ... para preservar
 * o historico de locacoes."
 *
 * =====================================================================
 * GENERICS nesta classe
 * =====================================================================
 * Os metodos publicos usam colecoes tipadas:
 *   salvarClientes(List<Cliente> clientes)
 *   carregarClientes() -> List<Cliente>
 *   salvarVeiculos(List<Veiculo> veiculos)
 *   carregarVeiculos() -> List<Veiculo>
 *   salvarContratos(List<Contrato> contratos)
 *   carregarContratos() -> List<Contrato>
 *
 * Assim, LocadoraService e PersistenciaService "conversam" sempre com
 * tipos seguros. A leitura verifica cada elemento antes de devolve-lo,
 * evitando aceitar arquivos corrompidos ou com tipos inesperados.
 *
 * Estrategia: SERIALIZACAO BINARIA Java (ObjectOutputStream /
 * ObjectInputStream). Vantagens para um trabalho academico:
 *   - Nao exige bibliotecas externas (Gson, Jackson, etc.)
 *   - Preserva a hierarquia de objetos (Popular/Sedan/SUV continuam
 *     sendo do tipo correto ao serem relidos) — HERANCA + persistencia
 *   - Simples de implementar
 *
 * Arquivos gerados na pasta data/:
 *   clientes.dat   - lista de Cliente
 *   veiculos.dat   - lista de Veiculo (e subclasses)
 *   contratos.dat  - lista de Contrato
 *   comprovante_XXXXXXXX.txt - comprovantes exportados em texto legivel
 */
public class PersistenciaService {

    /** Caminho da pasta onde os arquivos serao gravados. */
    private final Path diretorioData;

    /**
     * @param caminhoDiretorio caminho relativo ou absoluto da pasta de dados
     *                         (ex.: "data"). A pasta e criada se nao existir.
     */
    public PersistenciaService(String caminhoDiretorio) {
        this.diretorioData = Paths.get(caminhoDiretorio);
        try {
            Files.createDirectories(diretorioData);
        } catch (IOException e) {
            System.err.println("Aviso: nao foi possivel criar diretorio de dados: " + e.getMessage());
        }
    }

    // ---------- CLIENTES (Generics: List<Cliente>) ----------

    /**
     * Grava a lista completa de clientes em clientes.dat.
     * GENERICS: parametro List<Cliente> — so aceita lista de Cliente.
     */
    public void salvarClientes(List<Cliente> clientes) throws IOException {
        salvarObjetoEmArquivo(clientes, diretorioData.resolve("clientes.dat"));
    }

    /**
     * Le a lista de clientes. Se o arquivo nao existir, retorna lista vazia.
     * Se estiver corrompido, informa o erro e preserva o arquivo.
     * GENERICS: retorno List<Cliente> tipado para o chamador.
     */
    public List<Cliente> carregarClientes() {
        return carregarLista("clientes.dat", Cliente.class);
    }

    // ---------- VEICULOS (Generics: List<Veiculo> — inclui subclasses) ----------

    /**
     * GENERICS + HERANCA: List<Veiculo> armazena Popular, Sedan e SUV
     * porque todos estendem Veiculo. Na desserializacao, o tipo real
     * de cada objeto e preservado pela serializacao Java.
     */
    public void salvarVeiculos(List<Veiculo> veiculos) throws IOException {
        salvarObjetoEmArquivo(veiculos, diretorioData.resolve("veiculos.dat"));
    }

    public List<Veiculo> carregarVeiculos() {
        return carregarLista("veiculos.dat", Veiculo.class);
    }

    // ---------- CONTRATOS ----------

    public void salvarContratos(List<Contrato> contratos) throws IOException {
        salvarObjetoEmArquivo(contratos, diretorioData.resolve("contratos.dat"));
    }

    public List<Contrato> carregarContratos() {
        return carregarLista("contratos.dat", Contrato.class);
    }

    // ---------- METODOS AUXILIARES PRIVADOS ----------

    /**
     * Carrega uma lista e valida os tipos dos elementos.
     * Arquivo ausente significa primeira execucao; arquivo invalido gera erro
     * para impedir que uma lista vazia sobrescreva dados potencialmente recuperaveis.
     */
    private <T> List<T> carregarLista(String nomeArquivo, Class<T> tipo) {
        Path arquivo = diretorioData.resolve(nomeArquivo);
        if (!Files.exists(arquivo)) {
            return new ArrayList<>();
        }

        try (ObjectInputStream ois = new ObjectInputStream(
                new BufferedInputStream(Files.newInputStream(arquivo)))) {
            Object objeto = ois.readObject();
            if (!(objeto instanceof List<?> lista)) {
                throw new IOException("O conteudo nao e uma lista valida.");
            }

            List<T> resultado = new ArrayList<>();
            for (Object item : lista) {
                if (!tipo.isInstance(item)) {
                    throw new IOException("O arquivo contem um registro de tipo inesperado.");
                }
                resultado.add(tipo.cast(item));
            }
            return resultado;
        } catch (IOException | ClassNotFoundException e) {
            throw new IllegalStateException(
                    "Nao foi possivel carregar " + nomeArquivo
                    + ". O arquivo foi preservado para evitar perda de dados. Detalhe: "
                    + e.getMessage(), e);
        }
    }

    /**
     * Grava as tres listas como uma operacao coordenada.
     * Primeiro prepara arquivos temporarios; depois substitui os originais.
     * Se alguma substituicao falhar, tenta restaurar os arquivos anteriores.
     */
    public void salvarDados(List<Cliente> clientes, List<Veiculo> veiculos,
                            List<Contrato> contratos) throws IOException {
        String identificador = UUID.randomUUID().toString();
        String[] nomes = {"clientes.dat", "veiculos.dat", "contratos.dat"};
        Object[] dados = {clientes, veiculos, contratos};
        Path[] temporarios = new Path[nomes.length];
        Path[] backups = new Path[nomes.length];
        boolean[] existiam = new boolean[nomes.length];
        boolean[] substituidos = new boolean[nomes.length];

        try {
            // Fase 1: prepara todos os arquivos sem tocar nos originais.
            for (int i = 0; i < nomes.length; i++) {
                temporarios[i] = diretorioData.resolve(nomes[i] + ".tmp-" + identificador);
                backups[i] = diretorioData.resolve(nomes[i] + ".bak-" + identificador);
                salvarObjetoEmArquivo(dados[i], temporarios[i]);
                existiam[i] = Files.exists(diretorioData.resolve(nomes[i]));
                if (existiam[i]) {
                    Files.copy(diretorioData.resolve(nomes[i]), backups[i],
                            StandardCopyOption.REPLACE_EXISTING);
                }
            }

            // Fase 2: substitui os arquivos originais.
            for (int i = 0; i < nomes.length; i++) {
                moverSubstituindo(temporarios[i], diretorioData.resolve(nomes[i]));
                substituidos[i] = true;
            }
        } catch (IOException erro) {
            // Restaura os arquivos que ja haviam sido substituidos.
            IOException erroRestauracao = null;
            for (int i = 0; i < nomes.length; i++) {
                if (substituidos[i]) {
                    Path original = diretorioData.resolve(nomes[i]);
                    try {
                        if (existiam[i] && Files.exists(backups[i])) {
                            moverSubstituindo(backups[i], original);
                        } else {
                            Files.deleteIfExists(original);
                        }
                    } catch (IOException falha) {
                        if (erroRestauracao == null) erroRestauracao = falha;
                        else erroRestauracao.addSuppressed(falha);
                    }
                }
            }
            if (erroRestauracao != null) erro.addSuppressed(erroRestauracao);
            throw erro;
        } finally {
            for (Path temporario : temporarios) {
                if (temporario != null) Files.deleteIfExists(temporario);
            }
            for (Path backup : backups) {
                if (backup != null) Files.deleteIfExists(backup);
            }
        }
    }

    private void salvarObjetoEmArquivo(Object objeto, Path arquivo) throws IOException {
        try (ObjectOutputStream oos = new ObjectOutputStream(
                new BufferedOutputStream(Files.newOutputStream(arquivo)))) {
            oos.writeObject(objeto);
        }
    }

    private void moverSubstituindo(Path origem, Path destino) throws IOException {
        try {
            Files.move(origem, destino, StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (java.nio.file.AtomicMoveNotSupportedException e) {
            Files.move(origem, destino, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /**
     * Exporta um documento (contrato/comprovante) em arquivo de TEXTO puro,
     * legivel por qualquer editor. Nome tipico: comprovante_A1B2C3D4.txt
     */
    public void exportarDocumentoTexto(String conteudo, String nomeArquivo) throws IOException {
        Path arquivo = diretorioData.resolve(nomeArquivo);
        Files.writeString(arquivo, conteudo);
    }
}
