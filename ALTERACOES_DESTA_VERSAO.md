# Alterações reunidas nesta versão

Este pacote preserva o projeto original e acrescenta a implementação construída nas etapas da conversa.

## Telas Swing adicionadas
- `TelaPrincipal`: menu lateral e área de trabalho interna.
- `TelaClientes`: cadastro, edição, pesquisa, listagem e exclusão protegida por histórico.
- `TelaVeiculos`: cadastro, edição, pesquisa, listagem e controle de manutenção.
- `TelaLocacoes`: abertura de locação com cliente e veículo disponível.
- `TelaDevolucoes`: fechamento de contrato e exibição/exportação do comprovante.
- `TelaRelatorios`: visualização e exportação do relatório de fechamento.
- `ClienteTableModel`, `VeiculoTableModel` e `ContratoTableModel`: modelos das tabelas Swing.

## Regras de negócio acrescentadas
- Edição e exclusão de clientes no `LocadoraService`.
- Edição e exclusão de veículos no `LocadoraService`.
- Bloqueio de exclusão de cliente/veículo com contratos no histórico.
- Bloqueio de alteração da categoria de um veículo já cadastrado.
- Exportação do relatório de fechamento.
- Validação para impedir data de devolução futura.

## Preparação MySQL
- `database/rota_segura.sql`: criação das tabelas `clientes`, `veiculos` e `contratos`.
- `ConexaoMySQL`: JDBC com credenciais por variáveis de ambiente.
- `TesteConexaoMySQL`: classe para testar conexão.

## O que ainda não está implementado
Os DAOs e a migração efetiva do `LocadoraService` para MySQL ainda não foram feitos. A aplicação Swing continua usando a persistência em arquivos `.dat`. O Connector/J também precisa ser adicionado ao Build Path no computador em que o projeto será executado.

## Verificação
Todos os arquivos Java foram compilados com JDK 17. Também foi executado um teste de fumaça que cadastrou cliente e veículo, abriu e fechou uma locação, conferiu a liberação do veículo e exportou o relatório.

## Revisao da Etapa 1 — correcao de referencias apos carregar arquivos
- `Contrato` agora permite reassociar o cliente e o veiculo oficiais carregados pelo servico.
- `LocadoraService` reconecta cada contrato aos objetos das listas principais ao iniciar.
- Contratos ativos restauram o status `OCUPADO` no veiculo oficial.
- Isso corrige um problema que ocorria porque clientes, veiculos e contratos sao desserializados de arquivos separados: sem a reconexao, a devolucao poderia liberar somente uma copia do veiculo.

### Testes desta revisao
- Compilacao de todos os fontes Java com JDK 17: aprovada.
- Teste de persistencia com encerramento/reabertura simulada: aprovado.
- Teste confirmou que o contrato e o cadastro principal compartilham as mesmas instancias de cliente e veiculo e que a devolucao libera o veiculo correto.
- Os dados originais incluidos no pacote tambem foram carregados e verificados.


## Revisao da Etapa 1 — validacoes e calculos
- CPF agora valida os dois digitos verificadores e rejeita sequencias repetidas.
- Telefone aceita 10 ou 11 digitos (com DDD) e armazena somente numeros.
- E-mail recebe validacao basica de formato.
- Quilometragem rejeita valores negativos, `NaN` e infinito.
- Contratos calculam e arredondam diarias, seguro, manutencao e total para centavos com `BigDecimal`.
- `Veiculo.calcularValorLocacao` tambem arredonda o total para duas casas decimais.
- Foi incluida a anotacao `@Override` que faltava em `SUV.calcularDiaria`.
- O teste automatizado foi atualizado para usar CPF valido e datas relativas ao dia de execucao.

### Testes desta revisao
- Compilacao completa com JDK 17: aprovada.
- Fluxo de cadastro, locacao, devolucao e relatorio: aprovado.
- Rejeicao de CPF com digitos repetidos: aprovada.
- Rejeicao de telefone e e-mail invalidos: aprovada.
- Rejeicao de quilometragem `NaN` e infinita: aprovada.
- Recalculo financeiro no fechamento e arredondamento para centavos: aprovado.


## Revisao da Etapa 1 — servicos e persistencia local
- `PersistenciaService` agora valida o tipo da lista e de cada registro ao carregar os arquivos `.dat`.
- Arquivo ausente continua representando primeira execucao; arquivo corrompido ou com conteudo inesperado agora gera erro explicito e nao e tratado como lista vazia.
- Foi criado `salvarDados`, que prepara os tres arquivos temporarios antes de substituir os arquivos oficiais e tenta restaurar os anteriores se uma substituicao falhar.
- `LocadoraService.salvarTudo` passou a propagar falhas de gravacao em vez de apenas imprimir uma mensagem no console.
- As telas de cadastro, manutencao, locacao e devolucao exibem uma mensagem quando ocorre falha de persistencia.
- O fechamento pela opcao Sair e pelo botao X da janela tenta salvar os dados antes de encerrar.
- A exportacao do comprovante tambem informa falha ao usuario em vez de apenas registrar o erro no console.

### Testes desta revisao
- Compilacao de todos os fontes Java com JDK 17: aprovada.
- Teste de cadastro, locacao, reabertura, devolucao e nova reabertura: aprovado.
- Teste de preservacao de arquivo corrompido: aprovado; a leitura bloqueou o arquivo sem substitui-lo por lista vazia.
- Teste de persistencia dos tres arquivos por `salvarDados`: aprovado.


## Revisao da interface Swing — organizacao, pesquisa e datas
- `TelaClientes` e `TelaVeiculos` agora permitem ordenar as tabelas pelas colunas e mantem a selecao correta mesmo com ordenacao.
- A pesquisa aceita acentos e letras maiusculas/minusculas, e pode ser acionada pelo botao ou pela tecla Enter.
- A pesquisa de clientes foi corrigida para nao retornar todos os registros quando o usuario pesquisa um nome sem numeros.
- Ao filtrar ou atualizar os registros, a selecao anterior e os campos do formulario sao limpos para evitar editar/excluir o registro errado.
- `TelaPrincipal` reutiliza uma tela interna ja aberta em vez de criar varias copias do mesmo modulo; ao fechar o modulo, ele pode ser aberto novamente.
- As datas informadas nas telas de locacao e devolucao agora usam resolucao estrita, rejeitando datas impossiveis como 31/02.

### Testes desta revisao
- Compilacao de todos os fontes Java com JDK 17: aprovada.
- `TesteRapido`: todos os testes automatizados passaram.
- Teste do formatador de datas: data valida aceita e data impossivel rejeitada.
- Teste de inicializacao das telas Swing em modo headless: aprovado.


## Revisao de locacoes e devolucoes — consistencia das operacoes
- `Contrato` ganhou `reverterDevolucao()`, usado somente para restaurar o estado anterior quando a gravacao dos arquivos falha.
- `LocadoraService.abrirLocacao` agora remove o contrato recem-criado e libera o veiculo se a persistencia falhar.
- `LocadoraService.devolverVeiculo` agora reabre o contrato, restaura os valores previstos e mantem o veiculo `OCUPADO` se a persistencia falhar.
- `TelaDevolucoes` diferencia falha ao fechar/salvar o contrato de falha ao exportar o comprovante. Se o TXT nao puder ser criado, informa que a devolucao foi salva e apresenta o aviso sem sugerir que o fechamento falhou.
- Foi adicionada a classe `TesteTransacoesLocacao`, que simula falhas de gravacao para verificar a reversao das operacoes.

### Testes desta revisao
- Compilacao de todos os fontes Java com JDK 17: aprovada.
- Teste de falha simulada ao abrir locacao: contrato removido da memoria e veiculo novamente disponivel.
- Teste de falha simulada ao devolver: contrato permanece ativo, data de devolucao e valores previstos sao restaurados e veiculo permanece ocupado.
- Teste do fluxo normal de abertura e devolucao: aprovado.
- `TesteRapido`: todos os testes automatizados passaram.


## Revisao de relatorios e testes gerais
- O relatorio agora usa `BigDecimal` para somar os valores dos contratos fechados, evitando acumular imprecisoes de ponto flutuante na soma do faturamento.
- Valores monetarios do relatorio sao apresentados no formato brasileiro (`R$`).
- O relatorio separa faturamento realizado de valores previstos em contratos ativos; locacoes ainda abertas nao entram no faturamento.
- Foi incluido faturamento por categoria de veiculo.
- Foi incluido detalhamento dos contratos fechados, com cliente, veiculo, periodo, dias cobrados e componentes do valor final.
- Foi incluida uma secao separada para contratos ativos e seus valores previstos.
- A classe `TesteRelatorio` verifica contratos fechados de categorias diferentes, contrato ativo, faturamento por categoria e igualdade entre o texto exibido e o TXT exportado.

### Testes desta revisao
- Compilacao de todos os fontes Java com JDK 17: aprovada.
- `TesteRapido`: todos os testes passaram.
- `TesteTransacoesLocacao`: todos os testes passaram.
- `TesteRelatorio`: aprovado, incluindo verificacao do TXT exportado.


## Etapa 5 — organizacao e documentacao
- README principal reescrito com requisitos, importacao no Eclipse, execucao, testes, funcionalidades e estado real da integracao MySQL.
- Removido o README duplicado da pasta interna de fontes; a documentacao oficial fica na raiz do projeto Eclipse.
- Criado `.gitignore` para artefatos de compilacao, logs, arquivos locais `.dat` e documentos gerados, reduzindo o risco de publicar dados de execucao. Os arquivos `.dat` existentes continuam no ZIP para preservar o estado local do projeto.
- Criada documentacao complementar em `docs/`: estrutura dos pacotes, roteiro de testes manuais, orientacoes de preparacao/publicacao no GitHub e roteiro de apresentacao.
- Mantidos `.project`, `.classpath`, fontes Java, script SQL e script de compilacao. Nenhum DAO ou integracao MySQL foi adicionado nesta etapa.


## Etapa 6.1 — Preparação da camada DAO MySQL

- Criado `ClienteDAO` com inserir, buscar, listar, atualizar e excluir.
- Criado `VeiculoDAO` com inserir, buscar, listar, atualizar, alterar status e excluir.
- Consultas usam `PreparedStatement` e recursos JDBC são fechados com `try-with-resources`.
- Mapeamento do banco recria `Popular`, `Sedan` e `SUV` e restaura `StatusVeiculo`.
- Documentada a configuração do Connector/J, das variáveis de ambiente e do teste de conexão.
- Os DAOs ainda não foram conectados ao `LocadoraService`; os arquivos `.dat` continuam sendo a persistência ativa nesta parte.


## Etapa 6 — Parte 2: integração de clientes e veículos

- `LocadoraService` agora possui modo de inicialização MySQL opcional.
- No modo MySQL, clientes e veículos são carregados pelos DAOs e as operações de cadastro, edição, exclusão e alteração de status são enviadas ao banco.
- `MainGUI` reconhece `ROTA_SEGURA_USAR_MYSQL=true`; sem essa variável, mantém o modo local anterior.
- As credenciais continuam externas: `ROTA_SEGURA_DB_USER` e `ROTA_SEGURA_DB_PASSWORD`.
- Locações e devoluções ficam bloqueadas no modo MySQL até a integração transacional de contratos.
- Os arquivos `.dat` não foram apagados e continuam sendo usados no modo local/como cópia auxiliar.


## Etapa 6 — Parte 3: contratos e transações MySQL
- Criado `ContratoDAO` para carregar o histórico, abrir locações e registrar devoluções.
- A abertura da locação bloqueia a linha do veículo e verifica disponibilidade e contratos ativos.
- Inserção do contrato e atualização do status do veículo ocorrem na mesma transação JDBC.
- Devolução atualiza contrato e veículo atomicamente, com rollback em caso de falha.
- `Contrato.reconstruir` restaura identificadores, datas e valores persistidos, preservando o histórico.
- O modo MySQL agora habilita as telas de locação e devolução; os arquivos `.dat` continuam preservados.
- Criado teste automatizado de reconstrução de contratos.


## Etapa 6 — Parte 4: migração controlada dos dados

- Criada `MigradorDadosMySQL`, com modo de simulação por padrão e execução explícita via `--executar`.
- A ferramenta valida duplicidades, referências entre contratos/clientes/veículos, contratos ativos e coerência de status antes de conectar ao banco.
- Importação feita em uma única transação, somente quando as três tabelas de destino estão vazias; qualquer falha provoca rollback.
- Arquivos `.dat` são preservados e nunca removidos ou sobrescritos pela ferramenta.
- Criado `TesteMigracaoDados` para validar os arquivos locais sem depender do servidor MySQL.
- Documentação de migração e configuração atualizada.


## Revisão final da integração MySQL
- Corrigido `VeiculoDAO.atualizar`: a edição dos dados cadastrais não altera mais o status operacional do veículo. O status permanece sob controle das operações de locação/devolução e manutenção.
- `ContratoDAO.listarTodos` agora rejeita inconsistências entre contratos ativos e status dos veículos, além de impedir mais de um contrato ativo para a mesma placa.
- Criado `TesteIntegracaoMySQL`, diagnóstico somente leitura que verifica conexão, schema, tabelas, carregamento pelos DAOs, CPFs/placas e coerência de contratos ativos/veículos ocupados.
- Criado `database/consultas_validacao.sql` para conferir totais e inconsistências no Workbench.
- Criado `docs/VALIDACAO_FINAL_MYSQL.md` com roteiro de diagnóstico, testes funcionais e reinicialização.
- Atualizada a documentação para refletir que contratos, locações e devoluções já estão integrados ao MySQL.

### Testes desta revisão
- Compilação Java 17 de todos os fontes: aprovada.
- `TesteRapido`: aprovado.
- `TesteTransacoesLocacao`: aprovado.
- `TesteRelatorio`: aprovado.
- `TesteReconstrucaoContrato`: aprovado.
- `TesteMigracaoDados`: aprovado.
- `TesteIntegracaoMySQL`: criado para execução no ambiente local com MySQL/Connector-J; não foi executado neste ambiente por não ter acesso ao servidor MySQL do usuário.
