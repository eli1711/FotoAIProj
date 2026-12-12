# Spec Delta

## Purpose

Controlar o acesso aos arquivos escolhidos pelo fotógrafo e manter caminhos, permissões e miniaturas no dispositivo, com catálogo isolado por conta.

## ADDED Requirements

### Requirement: RF-LOC-001 Acesso restrito à seleção
O sistema MUST conceder ao worker leitura apenas dos arquivos e pastas explicitamente selecionados. A seleção de um arquivo SHALL NOT autorizar seus vizinhos. Referências de operações posteriores SHALL ser opacas e limitadas à concessão vigente. Escrita SHALL ocorrer somente no catálogo e cache privados do aplicativo.

#### Scenario: Arquivo selecionado e arquivo vizinho
- **WHEN** o cliente registrar um arquivo selecionado e solicitar outro arquivo do mesmo diretório sem concessão
- **THEN** o worker recusará a segunda leitura sem revelar conteúdo ou metadados daquele arquivo

#### Scenario: Concessão revogada
- **WHEN** o fotógrafo revogar uma origem durante a importação
- **THEN** nenhuma nova leitura será iniciada por essa concessão e operações em andamento serão canceladas sem modificar originais

### Requirement: RF-LOC-001A Contenção e identidade da origem
O worker MUST recusar traversal, caminhos de dispositivo, streams alternativos e links ou junctions que escapem da seleção. MUST validar caminho real e identidade da origem na abertura e antes de confirmar o resultado. Origem removida ou substituída SHALL produzir estado explícito, sem leitura de outro volume por coincidência de caminho.

#### Scenario: Junction para fora da raiz
- **WHEN** uma pasta selecionada contiver link ou junction que aponte para um arquivo fora da raiz autorizada
- **THEN** o worker recusará a leitura externa e registrará erro seguro sem seguir o destino

#### Scenario: Volume removível substituído
- **WHEN** um volume for removido e outro volume ocupar o mesmo caminho ou letra
- **THEN** o vínculo original ficará indisponível e nenhum arquivo do novo volume será reutilizado sem nova seleção e validação de identidade

### Requirement: RF-LOC-002 Canal privado de importação
O worker MUST aceitar operações somente do cliente que o iniciou, por canal privado com segredo efêmero, versão de protocolo e perfil local verificados. Segredos SHALL NOT aparecer em argumentos, variáveis de ambiente, logs ou catálogo. Neste incremento o worker SHALL NOT expor serviço de rede ou receber tokens da conta remota.

#### Scenario: Cliente sem pareamento ou protocolo incompatível
- **WHEN** uma operação chegar sem handshake válido, com protocolo incompatível ou com segredo de instância anterior
- **THEN** o worker negará a operação antes de revelar arquivos, catálogo ou miniaturas

#### Scenario: Encerramento e reinício
- **WHEN** o aplicativo encerrar a sessão local ou reiniciar o worker
- **THEN** o canal e suas concessões serão invalidados e uma nova instância exigirá novo pareamento

### Requirement: RF-LOC-003 Catálogo privado por conta e dispositivo
O sistema MUST manter caminhos absolutos, identidades de volumes, permissões e miniaturas somente no dispositivo e no perfil correspondente à conta ativa. Dados remotos SHALL conter apenas identificadores opacos e metadados permitidos. Logout ou troca de conta SHALL bloquear o catálogo anterior e encerrar suas operações.

#### Scenario: Troca de conta durante importação
- **WHEN** o fotógrafo sair da conta A e entrar na conta B enquanto houver trabalho de A
- **THEN** o worker de A será encerrado, seus resultados tardios serão descartados pela sessão de B e B não verá caminhos, miniaturas ou pendências de A
- **AND** os originais permanecerão no disco e o catálogo de A não será apagado automaticamente

#### Scenario: Mesmo projeto em outro computador
- **WHEN** a conta consultar em outro dispositivo os metadados de uma fotografia importada
- **THEN** o original aparecerá não vinculado nesse dispositivo, sem receber caminho, permissão ou miniatura do computador de origem

### Requirement: RF-LOC-003A Vínculo seguro com o conteúdo
O catálogo SHALL identificar arquivos por referência opaca, localização autorizada e hash de conteúdo. A vinculação de uma localização alternativa MUST exigir seleção explícita e igualdade do hash integral. Diferença de conteúdo SHALL preservar o vínculo anterior e informar a incompatibilidade.

#### Scenario: Cópia idêntica e arquivo diferente
- **WHEN** o fotógrafo vincular uma cópia autorizada a uma fotografia existente
- **THEN** o vínculo será aceito somente se o hash integral coincidir e um hash diferente não substituirá a identidade da fotografia

### Requirement: RF-LOC-006 Confirmações pendentes e recuperação
O sistema SHALL persistir resultados locais válidos e confirmações de metadados pendentes no perfil de origem. Reenvio SHALL usar identidade estável e sessão válida da mesma conta. Após interrupção do processo, itens incompletos SHALL aparecer interrompidos; retomada SHALL exigir revalidação das permissões, sem afirmar recuperação automática de lotes completos.

#### Scenario: Reinício antes do envio de metadados
- **WHEN** o aplicativo reiniciar após confirmar localmente uma fotografia e antes do envio remoto
- **THEN** o resultado permanecerá pendente para reenvio autenticado pela mesma conta, sem expor o caminho ao backend

#### Scenario: Interrupção durante decodificação
- **WHEN** o worker encerrar durante a leitura de um item
- **THEN** o item não será confirmado como importado e aparecerá interrompido ao reabrir o perfil
- **AND** a retomada exigirá concessão válida e não reutilizará miniatura parcial

### Requirement: RF-LOC-007 Operações e recursos limitados
O worker MUST oferecer apenas operações de importação, concessões, consulta de estado, miniaturas e vínculos do catálogo. MUST rejeitar comandos desconhecidos, payloads excessivos e parâmetros de execução arbitrária. Fila, decodificação e cache SHALL ter limites finitos, com falhas apresentadas sem comprometer originais.

#### Scenario: Comando arbitrário e mensagem excessiva
- **WHEN** um cliente enviar pedido de shell, URL remota, caminho livre para escrita ou mensagem acima do limite
- **THEN** o worker recusará a operação sem executá-la e sem registrar segredos ou caminhos privados

#### Scenario: Cache sem espaço
- **WHEN** o cache atingir seu limite ou o disco ficar sem espaço durante a miniatura
- **THEN** o sistema limpará temporários incompletos, apresentará erro recuperável e preservará o original
