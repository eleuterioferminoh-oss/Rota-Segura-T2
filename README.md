# Rota Segura — Sistema de Locação de Veículos

Nome completo: Hugo Eleutério Fermino

Projeto acadêmico desenvolvido em **Java 17+**, com interface gráfica **Swing** e organização em camadas. O projeto pode ser importado no Eclipse e as telas podem ser inspecionadas pelo WindowBuilder.

## Situação atual

- Interface Swing para clientes, veículos, locações, devoluções e relatórios.
- Regras de negócio concentradas em `LocadoraService` e nas classes do pacote `model`.
- Persistência local em arquivos `.dat`, por meio de `PersistenciaService`.
- Testes automatizados para regras gerais, transações locais, relatórios, reconstrução de contratos e pré-validação de migração.
- Integração MySQL nos DAOs de clientes, veículos e contratos, com transações JDBC para locações e devoluções.
- Ferramenta de pré-validação e importação dos arquivos `.dat` para um banco MySQL vazio, sem apagar os arquivos de origem.
- Diagnóstico `TesteIntegracaoMySQL`, somente leitura, para validar conexão, tabelas, DAOs e coerência entre contratos ativos e veículos ocupados.
- A conexão foi preparada para o ambiente local; o diagnóstico e os testes funcionais devem ser executados no computador que hospeda o MySQL.

## Requisitos

- JDK 17 ou superior.
- Eclipse IDE com suporte a projetos Java.
- WindowBuilder é opcional; serve para inspecionar/editar as telas Swing.
- Para o modo MySQL: MySQL Server, Workbench e MySQL Connector/J.

## Importar no Eclipse

1. Extraia o arquivo ZIP.
2. No Eclipse, acesse **File → Import → Existing Projects into Workspace**.
3. Selecione a pasta `rota-segura-ui-review`, que contém os arquivos `.project` e `.classpath`.
4. Conclua a importação e aguarde a compilação automática.
5. Abra `rota-segura/src/main/java/com/rotasegura/main/MainGUI.java`.
6. Clique com o botão direito e escolha **Run As → Java Application**.

> Importante: a pasta de fontes está configurada no `.classpath` como `rota-segura/src/main/java`. Não mova essa pasta sem atualizar o `.classpath`.

## Executar pelo terminal

O script está dentro da pasta `rota-segura`:

```bash
cd rota-segura
bash compilar_e_executar.sh
```

O script compila os fontes em `out/` e inicia `com.rotasegura.main.MainGUI`. Requer JDK configurado no `PATH`. Para iniciar em modo MySQL pelo terminal, defina também `MYSQL_CONNECTOR_JAR` com o caminho completo do `.jar` do Connector/J, além das variáveis de ambiente do banco.

## Executar os testes automatizados

No Eclipse, execute cada classe abaixo com **Run As → Java Application**:

- `com.rotasegura.main.TesteRapido` — validações e fluxo geral de cadastro, locação e devolução.
- `com.rotasegura.main.TesteTransacoesLocacao` — verifica a reversão do estado em falhas simuladas de gravação.
- `com.rotasegura.main.TesteRelatorio` — verifica faturamento, categorias, contratos ativos/fechados e exportação TXT.
- `com.rotasegura.main.TesteReconstrucaoContrato` — verifica a reconstrução do histórico de contratos.
- `com.rotasegura.main.TesteMigracaoDados` — valida os arquivos `.dat` para migração sem conectar ao MySQL.
- `com.rotasegura.main.TesteIntegracaoMySQL` — diagnóstico somente leitura do banco real; requer Connector/J e variáveis de ambiente configuradas.

Os testes automatizados locais usam diretórios temporários e não devem modificar os arquivos de dados reais da pasta `data/`. `TesteIntegracaoMySQL` é diferente: ele acessa o banco configurado, mas somente lê dados.

## Estrutura do projeto

```text
rota-segura-ui-review/
├── .project
├── .classpath
├── .gitignore
├── README.md
├── ALTERACOES_DESTA_VERSAO.md
├── database/
│   └── rota_segura.sql
├── data/                         # persistência local e arquivos gerados
├── docs/                         # documentação de apoio
└── rota-segura/
    ├── compilar_e_executar.sh
    └── src/main/java/com/rotasegura/
        ├── exception/             # exceções do domínio
        ├── gui/                   # telas Swing e modelos de tabela
        ├── main/                  # pontos de entrada e testes
        ├── model/                 # entidades e categorias de veículos
        ├── migracao/              # pré-validação e importação controlada para MySQL
        ├── service/               # regras de negócio e persistência local
        └── util/                  # conexão JDBC e utilitários
```

Mais detalhes: [docs/ESTRUTURA_DO_PROJETO.md](docs/ESTRUTURA_DO_PROJETO.md).

## Funcionalidades disponíveis

### Clientes
- Cadastrar, editar, pesquisar, listar e excluir.
- Impedir exclusão de cliente com contratos no histórico.
- Validar CPF, telefone e e-mail.

### Veículos
- Cadastrar, editar, pesquisar e listar veículos Popular, Sedan e SUV.
- Alterar estado de manutenção e liberar o veículo.
- Impedir exclusão de veículo com contratos no histórico.
- Preservar a categoria original ao editar os dados.

### Locações e devoluções
- Abrir locação para cliente e veículo disponível.
- Impedir locação de veículo ocupado.
- Calcular diárias, seguro, manutenção e total conforme a categoria.
- Finalizar contrato e liberar o veículo.
- Gerar/consultar comprovante de locação.
- Reverter alterações em memória quando a gravação local falha.

### Relatórios
- Exibir faturamento realizado de contratos fechados.
- Separar contratos ativos e seus valores previstos.
- Apresentar faturamento por categoria e detalhamento dos contratos.
- Exportar relatório em TXT.

## Persistência local e arquivos de dados

No modo local, o programa utiliza os arquivos `.dat` na pasta `data/`. No modo MySQL, clientes, veículos e contratos são carregados e gravados no banco; os arquivos `.dat` antigos são preservados como cópia local e não são atualizados nesse modo. Faça cópias de segurança antes de testar com dados importantes. A pasta também pode receber comprovantes e relatórios exportados.

O `.gitignore` evita incluir automaticamente arquivos `.dat` e documentos gerados no Git. **Antes de publicar o repositório**, confira se os arquivos locais não contêm dados pessoais ou informações que não devam ser compartilhadas. Não envie dados reais de clientes ao GitHub.

## MySQL — etapa 6

`ClienteDAO`, `VeiculoDAO` e `ContratoDAO` estão conectados ao `LocadoraService`. Com `ROTA_SEGURA_USAR_MYSQL=true`, clientes, veículos e contratos são carregados e gravados no banco. A abertura de locação e a devolução utilizam transações JDBC para atualizar contrato e status do veículo de forma atômica, com bloqueio do veículo durante a abertura.

Para migrar os arquivos locais, execute primeiro `com.rotasegura.main.TesteMigracaoDados` ou `com.rotasegura.migracao.MigradorDadosMySQL` sem argumentos de execução: esse é o modo de simulação e não altera o banco. A importação real exige `--executar` e só é permitida quando as tabelas `clientes`, `veiculos` e `contratos` estiverem vazias. Os arquivos `.dat` não são removidos nem modificados. Faça uma cópia de segurança antes de importar.

Configure `ROTA_SEGURA_DB_USER` e `ROTA_SEGURA_DB_PASSWORD`; para iniciar a aplicação usando o banco, configure também `ROTA_SEGURA_USAR_MYSQL=true`. Execute `database/rota_segura.sql` no Workbench e adicione o MySQL Connector/J ao Build Path. Consulte [docs/INTEGRACAO_MYSQL_ETAPA6.md](docs/INTEGRACAO_MYSQL_ETAPA6.md). Execute `com.rotasegura.main.TesteIntegracaoMySQL` para um diagnóstico somente leitura e siga [docs/VALIDACAO_FINAL_MYSQL.md](docs/VALIDACAO_FINAL_MYSQL.md) para os testes funcionais. O ZIP não inclui o Connector/J; ele deve ser adicionado ao Build Path do Eclipse.

## Documentação complementar

- [Estrutura e responsabilidades dos pacotes](docs/ESTRUTURA_DO_PROJETO.md)
- [Roteiro de testes manuais](docs/ROTEIRO_DE_TESTES.md)
- [Validação final do MySQL](docs/VALIDACAO_FINAL_MYSQL.md)
- [Preparação do repositório GitHub](docs/GITHUB.md)
- [Roteiro para apresentação](docs/ROTEIRO_DE_APRESENTACAO.md)
- [Histórico de alterações](ALTERACOES_DESTA_VERSAO.md)
